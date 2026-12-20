"""Проверка установки без Docker, JVM и доступа к профилям клиентов."""
import json
import subprocess
import sys
import threading
import unittest
import uuid
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

PROBE = Path(__file__).resolve().parents[1] / "setup-ru-bizgen-mcp/scripts/check_mcp.py"


class Handler(BaseHTTPRequestHandler):
    """Локальный сервер записывает последовательность запросов и имитирует разные ответы."""

    def log_message(self, *args):
        pass

    def reply(self, body, content_type="application/json", session=False):
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        if session:
            self.send_header("Mcp-Session-Id", "session-1")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        self.server.calls.append(self.path)
        self.reply(b'{"status":"UP"}')

    def do_POST(self):
        request = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        method = request["method"]
        self.server.calls.append(method)
        if method == "initialize":
            name = "other" if self.server.mode == "foreign" else "ru-bizgen"
            result = {"serverInfo": {"name": name, "version": "1"}, "protocolVersion": "2025-11-25"}
        elif not self.session_valid():
            self.send_error(400)
            return
        elif method == "notifications/initialized":
            self.send_response(202)
            self.end_headers()
            return
        elif method == "tools/list":
            result = {"tools": [{"name": "ru-bizgen_generator_" + category}
                                for category in ("technical", "banking", "legal", "geo", "personal")]}
        else:
            self.server.params = request["params"]
            values = [str(uuid.UUID(int=i)) for i in range(3)]
            if self.server.mode == "duplicate":
                values[2] = values[0]
            result = {"structuredContent": {"type": "uuid", "values": values, "count": 3,
                                            "requestedCount": 3, "partial": self.server.mode == "partial"},
                      "content": [{"type": "text", "text": "\n".join(values)}]}
        message = {"jsonrpc": "2.0", "id": request["id"], "result": result}
        if self.server.mode == "sse":
            data = "\r\n".join("data: " + line for line in json.dumps(message, indent=2).splitlines())
            event = ': ping\r\n\r\ndata: {"id":99}\r\n\r\n' + data + "\r\n\r\n"
            self.reply(event.encode(), "text/event-stream; charset=utf-8", method == "initialize")
        else:
            self.reply(json.dumps(message).encode(), session=method == "initialize")

    def session_valid(self):
        return (self.path == "/mcp" and self.headers.get("Mcp-Session-Id") == "session-1"
                and self.headers.get("MCP-Protocol-Version") == "2025-11-25")

    def do_DELETE(self):
        if self.session_valid():
            self.server.calls.append("DELETE")
        self.reply(b"")


class ProbeTest(unittest.TestCase):
    def check_probe(self, mode):
        with HTTPServer(("127.0.0.1", 0), Handler) as server:
            server.mode, server.calls = mode, []
            worker = threading.Thread(target=server.serve_forever, args=(0.05,))
            worker.start()
            try:
                result = subprocess.run([sys.executable, str(PROBE), str(server.server_port)],
                                        cwd=PROBE.parents[2], capture_output=True, timeout=15)
            finally:
                server.shutdown()
                worker.join()
            self.assertNotIn(b"session-1", result.stdout + result.stderr)
            self.assertEqual(0 if mode in ("json", "sse") else 1, result.returncode, result.stderr)
            if mode == "foreign":
                self.assertEqual(["/health", "initialize"], server.calls)
            else:
                self.assertEqual(["/health", "initialize", "notifications/initialized", "tools/list",
                                  "tools/call", "DELETE"], server.calls)
                self.assertEqual({"name": "ru-bizgen_generator_technical", "arguments": {"type": "uuid", "count": 3}},
                                 server.params)

    def test_json(self):
        self.check_probe("json")

    def test_multiline_sse(self):
        self.check_probe("sse")

    def test_unrelated_healthy_server(self):
        self.check_probe("foreign")

    def test_duplicate(self):
        self.check_probe("duplicate")

    def test_partial(self):
        self.check_probe("partial")


if __name__ == "__main__":
    unittest.main()
