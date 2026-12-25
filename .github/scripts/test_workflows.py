"""Локальные проверки структуры GitHub Actions и команд Bash без обращения к GitHub."""

import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

import yaml

WORKFLOWS = Path(__file__).resolve().parents[1] / "workflows"
BUILD_COMMAND = "python3 .github/scripts/build_dokka.py"
SHA = "a" * 40


def workflow(name):
    return yaml.load((WORKFLOWS / name).read_text("utf-8"), Loader=yaml.BaseLoader)


def bash(script, **variables):
    executable = "bash"
    if os.name == "nt":
        executable = Path(shutil.which("git")).resolve().parents[1] / "bin/bash.exe"
    with tempfile.TemporaryDirectory() as directory:
        output = Path(directory, "output")
        summary = Path(directory, "summary")
        output.touch()
        summary.touch()
        env = dict(os.environ, GITHUB_OUTPUT=output.name, GITHUB_STEP_SUMMARY=summary.name, **variables)
        result = subprocess.run([executable, "--noprofile", "--norc", "-eo", "pipefail", "-c", script],
                                cwd=directory, env=env, capture_output=True, encoding="utf-8", errors="replace")
        return result, output.read_text("utf-8").strip(), summary.read_text("utf-8")


class WorkflowTest(unittest.TestCase):
    docs = workflow("docs.yml")
    build = docs["jobs"]["build"]
    deploy = docs["jobs"]["deploy"]
    steps = build["steps"]

    def test_ci_all_keeps_coverage_before_dokka(self):
        ci = workflow("ci-all.yml")
        self.assertEqual(ci["permissions"], {"contents": "read"})
        self.assertEqual(list(ci["jobs"]), ["build"])
        steps = ci["jobs"]["build"]["steps"]
        commands = [step.get("run") for step in steps]
        self.assertLess(commands.index("./gradlew check --no-daemon -PrunDistanceFinderTests"),
                        commands.index("./gradlew check :koverHtmlReport --no-daemon"))
        self.assertEqual(steps[-2]["with"]["name"], "kover-html-report")
        self.assertEqual(steps[-1], {"name": steps[-1]["name"], "run": BUILD_COMMAND})
        self.assertFalse(any("pages" in step.get("uses", "") for step in steps))

    def test_build_before_upload(self):
        self.assertEqual(self.docs["on"], {"push": {"branches": ["main", "dev"]}, "workflow_dispatch": ""})
        self.assertEqual(self.docs["permissions"], {"contents": "read"})
        self.assertNotIn("permissions", self.build)
        self.assertNotIn("environment", self.build)
        self.assertEqual(self.build["outputs"], {"channel": "${{ steps.channel.outputs.channel }}",
                                                 "revision": "${{ steps.docs.outputs.revision }}"})
        docs, preview, pages = self.steps[-3:]
        self.assertEqual(docs["run"], BUILD_COMMAND)
        self.assertEqual(docs["id"], "docs")
        self.assertEqual(preview["uses"], "actions/upload-artifact@v7")
        self.assertEqual(preview["with"], {"path": "build/dokka/html", "if-no-files-found": "error",
                                           "name": "dokka-dev-${{ steps.docs.outputs.revision }}"})
        self.assertEqual(pages["uses"], "actions/upload-pages-artifact@v5")
        self.assertEqual(pages["with"], {"path": "build/dokka/html"})
        self.assertFalse(any("upload" in step.get("uses", "") for step in self.steps[:-2]))
        # При таких условиях Actions применяет неявный success() после сборки и проверки HTML.
        self.assertNotIn("if", docs)
        for step in (self.build, docs, preview, pages):
            self.assertNotIn("continue-on-error", step)
        self.assertEqual(preview["if"], "steps.channel.outputs.channel == 'preview'")
        self.assertEqual(pages["if"], "steps.channel.outputs.channel == 'pages'")

    def route(self, ref, event="workflow_dispatch"):
        step = self.steps[0]
        self.assertEqual((step["id"], step["shell"]), ("channel", "bash"))
        result, output, _ = bash(step["run"], GITHUB_REF=ref, GITHUB_EVENT_NAME=event)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue(output.startswith("channel="), output)
        return output.removeprefix("channel=")

    def uploads(self, channel):
        return [step["uses"] for step in self.steps[-2:] if step["if"] == f"steps.channel.outputs.channel == '{channel}'"]

    def test_push_and_dispatch(self):
        for event in ("push", "workflow_dispatch"):
            for name, channel, action in (("main", "pages", "actions/upload-pages-artifact@v5"),
                                          ("dev", "preview", "actions/upload-artifact@v7")):
                with self.subTest(event=event, name=name):
                    self.assertIn(event, self.docs["on"])
                    selected = self.route("refs/heads/" + name, event)
                    self.assertEqual(selected, channel)
                    self.assertEqual(self.uploads(selected), [action])
                    self.assertEqual(self.deploy["if"] == f"needs.build.outputs.channel == '{selected}'", name == "main")

    def test_dispatch_outside_branches(self):
        for ref in ("refs/heads/other", "refs/heads/MAIN", "refs/heads/DEV", "refs/tags/main"):
            self.assertEqual(self.route(ref), "check")
        for channel in ("check", "", "unknown"):
            self.assertEqual(self.uploads(channel), [])
            self.assertNotEqual(self.deploy["if"], f"needs.build.outputs.channel == '{channel}'")

    def test_only_main_queues_a_deployment_in_either_order(self):
        self.assertEqual(set(self.docs["jobs"]), {"build", "deploy"})
        self.assertNotIn("concurrency", self.docs)
        self.assertNotIn("concurrency", self.build)
        self.assertEqual(self.deploy["concurrency"], {"group": "dokka-pages", "cancel-in-progress": "false",
                                                      "queue": "max"})
        self.assertEqual(self.deploy["needs"], "build")
        self.assertEqual(self.deploy["if"], "needs.build.outputs.channel == 'pages'")
        self.assertEqual(self.deploy["permissions"], {"contents": "read", "pages": "write", "id-token": "write"})
        self.assertEqual(self.deploy["environment"], "github-pages")
        for order in (("main", "dev"), ("dev", "main")):
            queue = []
            for name in order:
                channel = self.route("refs/heads/" + name)
                if self.deploy["if"] == f"needs.build.outputs.channel == '{channel}'":
                    queue.append((name, self.uploads(channel)))
            self.assertEqual(queue, [("main", ["actions/upload-pages-artifact@v5"])])

    def test_main_head_before_deploy(self):
        current, deploy = self.deploy["steps"]
        self.assertEqual((current["id"], current["shell"]), ("current", "bash"))
        self.assertEqual(current["env"], {"BUILT_SHA": "${{ needs.build.outputs.revision }}",
                                           "GH_TOKEN": "${{ github.token }}"})
        self.assertEqual(deploy["if"], "steps.current.outputs.publish == 'true'")
        self.assertEqual(deploy["uses"], "actions/deploy-pages@v5")
        self.assertNotIn("with", deploy)
        stub = """gh() {
          [[ "$*" == 'api repos/test/project/git/ref/heads/main --jq .object.sha' ]] || return 2
          [[ "$RESPONSE" != error ]] || return 1
          echo "$RESPONSE"
        }
        """
        for response in (SHA, "b" * 40, "error", ""):
            with self.subTest(response=response):
                result, output, summary = bash(stub + current["run"], BUILT_SHA=SHA,
                                                GITHUB_REPOSITORY="test/project", RESPONSE=response)
                self.assertEqual(result.returncode, int(response in ("error", "")), result.stderr)
                self.assertEqual(output, "publish=true" if response == SHA else "")
                if response == "b" * 40:
                    self.assertIn(SHA, summary)
                    self.assertIn(response, summary)


if __name__ == "__main__":
    unittest.main()
