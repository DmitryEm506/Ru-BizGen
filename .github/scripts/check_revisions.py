"""Сверяет ссылки в двух готовых сайтах Dokka с объявлениями в истории Git."""

import argparse
import re
import subprocess
from pathlib import Path


# В двух версиях FIOGenerator.kt объявление находится на разных строках.
DECLARATIONS = {
    "ru-bizgen-core/src/main/kotlin/ru/eda/plgn/bizgen/core/generator/impl/FIOGenerator.kt": "FIOFullGenerator",
    "ru-bizgen-plugin/src/main/kotlin/ru/eda/plgn/bizgen/plugin/BizGenMainAction.kt": "BizGenMainAction",
    "ru-bizgen-perf/src/jmh/kotlin/ru/eda/plgn/bizgen/perf/bench/impl/InnLegalGeneratorBenchmark.kt": "InnLegalGeneratorBenchmark",
}


def check_revision(site: Path, revision: str) -> str:
    sha = subprocess.check_output(["git", "rev-parse", "--verify", "--end-of-options", f"{revision}^{{commit}}"],
                                  text=True).strip()
    for path, declaration in DECLARATIONS.items():
        source = subprocess.check_output(["git", "show", f"{sha}:{path}"], encoding="utf-8")
        line, = [n for n, text in enumerate(source.splitlines(), 1) if re.match(rf"class {declaration}\b", text)]
        href = f'https://github.com/DmitryEm506/Ru-BizGen/blob/{sha}/{path}#L{line}'
        module = site / path.split("/")[0]
        if not any(f'href="{href}"' in page.read_text("utf-8") for page in module.rglob("index.html")):
            raise ValueError(f"В {module} нет ссылки на объявление {declaration}: {href}")
        print(f"{sha} {declaration} #L{line}")
    return sha


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("site_a", type=Path)
    parser.add_argument("revision_a")
    parser.add_argument("site_b", type=Path)
    parser.add_argument("revision_b")
    args = parser.parse_args()
    first = check_revision(args.site_a, args.revision_a)
    second = check_revision(args.site_b, args.revision_b)
    if first == second:
        parser.error("Для проверки нужны два разных коммита")
