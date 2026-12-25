"""Проверяет распакованный архив dev через HTTP. Запускать после сборки Dokka."""

import json
import shutil
import subprocess
import tempfile
from contextlib import closing
from functools import partial
from html.parser import HTMLParser
from http.client import HTTPConnection
from http.server import HTTPServer, SimpleHTTPRequestHandler
from pathlib import Path
from threading import Thread
from urllib.parse import urljoin
from zipfile import ZipFile

from build_dokka import MODULES, check_site
from test_workflows import workflow


class Links(HTMLParser):
    def __init__(self, port, path):
        super().__init__()
        self.origin = f"http://127.0.0.1:{port}/"
        self.base = urljoin(self.origin, path)
        self.links = set()
        self.feed(get(port, path))

    def handle_starttag(self, tag, attrs):
        for key, value in attrs:
            if key in ("href", "src", "data-guides-url") and value:
                self.links.add(urljoin(self.base, value))

    def require(self, path):
        if self.origin + path not in self.links:
            raise ValueError(f"На странице {self.base} не найден адрес {path}")


def get(port, path):
    with closing(HTTPConnection("127.0.0.1", port, timeout=5)) as connection:
        connection.request("GET", "/" + path)
        response = connection.getresponse()
        content = response.read()
        if response.status != 200 or not content:
            raise ValueError(f"{path}: HTTP {response.status}, {len(content)} байт")
        return content.decode("utf-8")


def check_preview():
    steps = workflow("docs.yml")["jobs"]["build"]["steps"]
    upload, = [step["with"] for step in steps if step.get("if") == "steps.channel.outputs.channel == 'preview'"]
    sha = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    name = upload["name"].replace("${{ steps.docs.outputs.revision }}", sha)
    if name != "dokka-dev-" + sha:
        raise ValueError(name)
    with tempfile.TemporaryDirectory() as directory:
        archive = shutil.make_archive(str(Path(directory, name)), "zip", upload["path"])
        root = Path(directory, "site")
        with ZipFile(archive) as bundle:
            print(f"{name}.zip — записей в архиве: {len(bundle.namelist())}")
            bundle.extractall(root)
        check_site(root, sha)
        handler = partial(SimpleHTTPRequestHandler, directory=str(root))
        with HTTPServer(("127.0.0.1", 0), handler) as server:
            thread = Thread(target=server.serve_forever)
            thread.start()
            try:
                check_navigation(server.server_port)
            finally:
                server.shutdown()
                thread.join()


def check_navigation(port):
    index = Links(port, "")
    paths = [f"{module}/index.html" for module in MODULES]
    for path in paths + ["images/kover/index.html"]:
        index.require(path)
        get(port, path)
    manifest = "images/presentations/guides.json"
    index.require(manifest)
    for guide in json.loads(get(port, manifest)):
        path = guide["href"]
        page = Links(port, path)
        for resource in ("styles.css", "app.js"):
            asset = "images/presentation-template/" + resource
            page.require(asset)
            get(port, asset)


if __name__ == "__main__":
    check_preview()
