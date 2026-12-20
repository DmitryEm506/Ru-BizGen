"""Проверка локального Ru BizGen через Streamable HTTP без изменения клиента."""
import argparse
import http.client
import json
import sys
import time
import uuid

MAX_BYTES = 1024 * 1024
CATEGORIES = {"technical", "banking", "legal", "geo", "personal"}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_result(response, request_id):
    """Прочитать JSON или нужное событие SSE, ограничив размер и ожидание."""
    if response.getheader("Content-Type", "").split(";")[0].strip() == "text/event-stream":
        lines = []
        remaining = MAX_BYTES
        deadline = time.monotonic() + 10
        while remaining > 0 and time.monotonic() < deadline:
            line = response.readline(remaining + 1)
            remaining -= len(line)
            if not line or remaining < 0:
                break
            line = line.rstrip(b"\r\n")
            if line.startswith(b"data:"):
                lines.append(line[5:].lstrip())
            elif not line and lines:
                event = json.loads(b"\n".join(lines))
                lines.clear()
                if event.get("id") == request_id:
                    return event
        raise ValueError("нет ожидаемого события SSE")
    data = response.read(MAX_BYTES + 1)
    require(len(data) <= MAX_BYTES, "слишком большой ответ")
    return json.loads(data)


class Probe:
    """Отдельная короткоживущая сессия без авторизации и переходов по ссылкам."""

    def __init__(self, port):
        self.port = port
        self.headers = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
        self.stage = "GET /health"

    def request(self, method, request_id=None, **params):
        self.stage = method
        body = {"jsonrpc": "2.0", "method": method, "params": params}
        if request_id is not None:
            body["id"] = request_id
        connection = http.client.HTTPConnection("127.0.0.1", self.port, timeout=10)
        try:
            connection.request("POST", "/mcp", json.dumps(body), self.headers)
            with connection.getresponse() as response:
                require(200 <= response.status < 300, f"HTTP {response.status}")
                if request_id is None:
                    return
                message = read_result(response, request_id)
                require(message.get("jsonrpc") == "2.0" and message.get("id") == request_id,
                        "неверный ответ JSON-RPC")
                require("error" not in message and "result" in message, "ошибка JSON-RPC")
                result = message["result"]
                if method == "initialize":
                    require(result["serverInfo"]["name"] == "ru-bizgen", "обнаружен другой сервер")
                    self.headers["MCP-Protocol-Version"] = result["protocolVersion"]
                    session = response.getheader("Mcp-Session-Id")
                    if session:
                        self.headers["Mcp-Session-Id"] = session
                return result
        finally:
            connection.close()

    def check(self):
        connection = http.client.HTTPConnection("127.0.0.1", self.port, timeout=5)
        try:
            connection.request("GET", "/health")
            with connection.getresponse() as response:
                require(response.status == 200 and json.loads(response.read(4096)).get("status") == "UP",
                        "нет статуса UP")
        finally:
            connection.close()
        self.request("initialize", 1, protocolVersion="2025-11-25", capabilities={},
                     clientInfo={"name": "setup-ru-bizgen", "version": "1"})
        self.request("notifications/initialized")
        tools = self.request("tools/list", 2)["tools"]
        expected = {"ru-bizgen_generator_" + category for category in CATEGORIES}
        require({tool["name"] for tool in tools} == expected, "не совпадает список инструментов")
        result = self.request("tools/call", 3, name="ru-bizgen_generator_technical",
                              arguments={"type": "uuid", "count": 3})
        require(not result.get("isError"), "инструмент вернул ошибку")
        data = result["structuredContent"]
        values = data["values"]
        require(data["type"] == "uuid" and data["count"] == data["requestedCount"] == 3
                and data["partial"] is False, "неверные параметры пакета")
        require(isinstance(values, list) and len(values) == 3 and len({uuid.UUID(v) for v in values}) == 3,
                "ожидались три разных UUID")
        content = result["content"]
        require(len(content) == 1 and content[0]["type"] == "text" and content[0]["text"] == "\n".join(values),
                "текст не совпадает с массивом значений")

    def close(self):
        if "Mcp-Session-Id" not in self.headers:
            return
        connection = http.client.HTTPConnection("127.0.0.1", self.port, timeout=3)
        try:
            connection.request("DELETE", "/mcp", headers=self.headers)
            connection.getresponse().close()
        except (OSError, http.client.HTTPException):
            pass
        finally:
            connection.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("port", type=int, nargs="?", default=8081)
    args = parser.parse_args()
    if not 1 <= args.port <= 65535:
        parser.error("допустим порт 1…65535")
    probe = Probe(args.port)
    try:
        probe.check()
    except (OSError, http.client.HTTPException, ValueError, KeyError, TypeError, AttributeError, IndexError) as error:
        # Не печатать тело ответа или заголовки постороннего сервиса.
        print(f"Ошибка на этапе {probe.stage} ({type(error).__name__})", file=sys.stderr)
        return 1
    finally:
        probe.close()
    print(f"Сервер http://127.0.0.1:{args.port}/mcp проверен. Пять категорий, три разных UUID.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
