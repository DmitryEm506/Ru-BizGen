"""Сборка документации из корня репозитория для docs и ci-all."""

import json
import os
import re
import subprocess
from pathlib import Path

SITE = Path("build/dokka/html")
MODULES = ("ru-bizgen-core", "ru-bizgen-plugin", "ru-bizgen-perf")
REPOSITORY = "https://github.com/DmitryEm506/Ru-BizGen/blob"


def require_file(path: Path) -> None:
    if not path.is_file() or not path.stat().st_size:
        raise ValueError(f"Файл отсутствует или пуст: {path}")


def check_guides(site: Path) -> None:
    manifest = site / "images/presentations/guides.json"
    require_file(manifest)
    try:
        guides = json.loads(manifest.read_text("utf-8"))
    except ValueError as error:
        raise ValueError(f"Ошибка чтения {manifest}: {error}") from error
    if not isinstance(guides, list) or not guides:
        raise ValueError(f"Ожидается непустой список в {manifest}")
    for guide in guides:
        href = guide.get("href") if isinstance(guide, dict) else None
        if not isinstance(href, str) or not re.fullmatch(r"images/presentations/[a-z0-9]+(?:-[a-z0-9]+)*/index\.html", href):
            raise ValueError(f"Неверный href в {manifest}: {href!r}")
        require_file(site / href)
    for resource in ("styles.css", "app.js"):
        require_file(site / "images/presentation-template" / resource)


def check_sources(site: Path, revision: str, module: str) -> None:
    # Проверяем только ссылки Dokka на объявления. В KDoc могут быть другие ссылки на GitHub.
    marker = 'data-element-type="source-link"'
    prefix = f"{REPOSITORY}/{revision}/"
    source_set = "jmh" if module == "ru-bizgen-perf" else "main"
    count = 0
    found = False
    for page in (site / module).rglob("*.html"):
        html = page.read_text("utf-8")
        links = re.findall(marker + r'>\(<a href="([^"]+)"', html)
        if len(links) != html.count(marker):
            raise ValueError(f"Не удалось прочитать ссылку на исходник в {page}")
        for href in links:
            match = re.fullmatch(rf"({module}/src/(main|jmh)/kotlin/[\w/-]+\.kt)#L[1-9][0-9]*",
                                 href.removeprefix(prefix))
            if not href.startswith(prefix) or not match or not Path(match[1]).is_file():
                raise ValueError(f"Неверная ссылка на исходник в {page}: {href}")
            found |= match[2] == source_set
            count += 1
    if not found:
        raise ValueError(f"В {site / module} нет ссылок на src/{source_set}/kotlin")
    print(f"{module}: проверено ссылок на исходники — {count}")


def check_site(site: Path, revision: str) -> None:
    require_file(site / "index.html")
    require_file(site / "images/kover/index.html")
    check_guides(site)
    for module in MODULES:
        require_file(site / module / "index.html")
        check_sources(site, revision, module)


def commit(ref: str) -> str:
    return subprocess.check_output(
        ["git", "rev-parse", "--verify", f"{ref}^{{commit}}"], text=True
    ).strip()


def build() -> None:
    sha = os.environ.get("GITHUB_SHA", "")
    if not re.fullmatch(r"[0-9a-f]{40}", sha):
        raise ValueError("Ожидается полный GITHUB_SHA")
    revision = commit("HEAD")
    if commit(sha) != revision:
        raise ValueError(f"Коммит события {sha} не совпадает с HEAD {revision}")

    wrapper = "gradlew.bat" if os.name == "nt" else "gradlew"
    subprocess.run(
        [str(Path(wrapper).resolve()), "dokkaGenerateHtml", f"-PdokkaRevision={revision}", "--no-daemon"],
        check=True,
    )
    check_site(SITE, revision)
    with Path(os.environ["GITHUB_OUTPUT"]).open("a", encoding="utf-8") as output:
        print(f"revision={revision}", file=output)


if __name__ == "__main__":
    build()
