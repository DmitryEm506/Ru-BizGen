"""Проверка публикации MCP через Docker Compose без запуска контейнеров."""
import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

COMPOSE = Path(__file__).resolve().parents[3] / "docker-compose.yml"


class ComposePortsTest(unittest.TestCase):
    @staticmethod
    def config(**settings):
        # Исключаем влияние переменных разработчика и локального .env.
        env = {key: value for key, value in os.environ.items() if key not in ("MCP_BIND_ADDRESS", "MCP_PORT")}
        with tempfile.TemporaryDirectory() as directory:
            env_file = Path(directory) / ".env"
            env_file.write_text("".join(f"{key}={value}\n" for key, value in settings.items()), encoding="utf-8")
            result = subprocess.run(
                ["docker", "compose", "--env-file", str(env_file), "-f", str(COMPOSE), "config", "--format", "json"],
                env=env, capture_output=True, timeout=30,
            )
        return result

    def check_port(self, address, port, **settings):
        result = self.config(**settings)
        self.assertEqual(0, result.returncode, result.stderr)
        ports = json.loads(result.stdout)["services"]["ru-bizgen-mcp"]["ports"]
        self.assertEqual(1, len(ports))
        binding = ports[0]
        self.assertEqual(address, binding.get("host_ip"))
        self.assertEqual(port, binding["published"])
        self.assertEqual(8081, binding["target"])
        self.assertEqual("tcp", binding["protocol"])

    def test_default(self):
        self.check_port("127.0.0.1", "8081")

    def test_empty_values(self):
        self.check_port("127.0.0.1", "8081", MCP_BIND_ADDRESS="", MCP_PORT="")

    def test_custom_port(self):
        self.check_port("127.0.0.1", "19081", MCP_PORT="19081")
        self.check_port("127.0.0.1", "19081", MCP_BIND_ADDRESS="", MCP_PORT="19081")

    def test_explicit_address(self):
        self.check_port("192.0.2.10", "8081", MCP_BIND_ADDRESS="192.0.2.10")
        self.check_port("192.0.2.10", "19081", MCP_BIND_ADDRESS="192.0.2.10", MCP_PORT="19081")

    def test_migration(self):
        self.assertNotEqual(0, self.config(MCP_PORT="127.0.0.1:19081").returncode)
        self.check_port("127.0.0.1", "19081", MCP_BIND_ADDRESS="127.0.0.1", MCP_PORT="19081")


if __name__ == "__main__":
    unittest.main()
