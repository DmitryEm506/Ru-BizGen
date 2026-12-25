"""Проверка ревизии и комплекта HTML в отдельном репозитории без сети и Gradle."""

import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("build_dokka.py").resolve()
SITE = Path("build/dokka/html")
MANIFEST = "images/presentations/guides.json"
GUIDE = "images/presentations/example/index.html"
KOVER = "images/kover/index.html"
STYLE = "images/presentation-template/styles.css"
APP = "images/presentation-template/app.js"


class RevisionTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.output = self.root / "output"
        self.call = self.root / "gradle-args"
        self.git("init", "-q")
        self.git("commit", "-q", "--allow-empty", "-m", "Первый")
        self.before = self.git("rev-parse", "HEAD")
        self.git("commit", "-q", "--allow-empty", "-m", "Второй")
        self.head = self.git("rev-parse", "HEAD")
        self.site = self.root / SITE
        for path in ("index.html", KOVER, GUIDE, STYLE, APP):
            file = self.site / path
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_text("OK")
        (self.site / MANIFEST).write_text('[{"href":"' + GUIDE + '"}]')
        for module, source_set in (("core", "main"), ("plugin", "main"), ("perf", "jmh")):
            path = f"ru-bizgen-{module}/src/{source_set}/kotlin/Test.kt"
            (self.root / path).parent.mkdir(parents=True)
            (self.root / path).write_text("class Test")
            page = self.site / f"ru-bizgen-{module}/index.html"
            page.parent.mkdir()
            page.write_text(f'<span data-element-type="source-link">(<a href="https://github.com/'
                            f'DmitryEm506/Ru-BizGen/blob/{self.head}/{path}#L1">source</a>)</span>')
        if os.name == "nt":
            (self.root / "gradlew.bat").write_text("@echo %* > gradle-args\n", encoding="ascii")
        else:
            wrapper = self.root / "gradlew"
            wrapper.write_text('#!/bin/sh\necho "$@" > gradle-args\n', encoding="ascii")
            wrapper.chmod(0o755)

    def git(self, *args):
        return subprocess.check_output([
            "git", "-c", "user.name=Test", "-c", "user.email=test@example.invalid",
            "-c", "commit.gpgSign=false", "-c", "tag.gpgSign=false", *args,
        ], cwd=self.root, text=True).strip()

    def run_build(self, sha):
        env = dict(os.environ, GITHUB_OUTPUT=str(self.output))
        if sha is None:
            env.pop("GITHUB_SHA", None)
        else:
            env["GITHUB_SHA"] = sha
        return subprocess.run([sys.executable, SCRIPT], cwd=self.root, env=env, capture_output=True)

    def test_wrong_revision_stops_before_gradle(self):
        for sha in (None, "", self.head[:8], "z" * 40, "0" * 40, self.before):
            with self.subTest(sha=sha):
                self.assertNotEqual(self.run_build(sha).returncode, 0)
                self.assertFalse(self.call.exists())
                self.assertFalse(self.output.exists())

    def test_commit_and_annotated_tag(self):
        self.git("tag", "-a", "v1", "-m", "Версия")
        for sha in (self.head, self.git("rev-parse", "v1")):
            with self.subTest(sha=sha):
                result = self.run_build(sha)
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertIn(f"-PdokkaRevision={self.head}", self.call.read_text().split())
        self.assertEqual(self.output.read_text().splitlines(), [f"revision={self.head}"] * 2)

    def test_gradle_failure(self):
        if os.name == "nt":
            (self.root / "gradlew.bat").write_text("@exit /b 1\n")
        else:
            (self.root / "gradlew").write_text("#!/bin/sh\nexit 1\n")
        self.assertNotEqual(self.run_build(self.head).returncode, 0)
        self.assertFalse(self.output.exists())

    def test_broken_site_stops_before_revision_output(self):
        original = self.root / "original"
        self.site.rename(original)
        perf = "ru-bizgen-perf/index.html"
        link = (original / perf).read_text()
        for path, content in (
            ("index.html", None), ("index.html", ""), (KOVER, ""), (MANIFEST, "{"),
            (MANIFEST, "[]"), (MANIFEST, '[{"href":"../index.html"}]'),
            (GUIDE, None), (STYLE, ""), (APP, None),
            ("ru-bizgen-core/index.html", "нет ссылок"), ("ru-bizgen-plugin/index.html", ""),
            (perf, link.replace(self.head, self.before)), (perf, link.replace("#L1", "#L0")),
            (perf, link.replace("Test.kt", "Other.kt")), (perf, link.replace("href", "bad")),
            (perf, link.replace("src/jmh", "src/main")),
        ):
            with self.subTest(path=path, content=content):
                shutil.copytree(original, self.site, dirs_exist_ok=True)
                if content is None:
                    (self.site / path).unlink()
                else:
                    (self.site / path).write_text(content, encoding="utf-8")
                result = self.run_build(self.head)
                self.assertNotEqual(result.returncode, 0)
                self.assertIn(Path(path).parent.name or Path(path).name, result.stderr.decode(errors="replace"))
                self.assertTrue(self.call.exists())
                self.assertFalse(self.output.exists())


if __name__ == "__main__":
    unittest.main()
