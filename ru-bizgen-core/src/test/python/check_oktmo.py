"""Сверка встроенных кодов городов с локальной выгрузкой Росстата от 01.10.2026."""

import argparse
import csv
import hashlib
from itertools import zip_longest
from pathlib import Path

RESOURCE = Path(__file__).resolve().parents[2] / "main/resources/ru/eda/plgn/bizgen/core/generator/impl/oktmo-cities.txt"
CSV_SHA256 = "2e3f1d24ebfcbcf050a1a706a77e7e9639a686749194bf5c6a8200ba598cf37a"
CITIES_SHA256 = "5b3a39ad426dfb08f298b25846f545c2c702fdfbe4ea5eb9c171a34a0bb508cf"
MUNICIPALITIES_SHA256 = "ae739727ba6eac61dfdf702dc8ad29c50e92025b0e6fcafa05e4ebf162c8d7ee"


def normalized(codes, count, checksum):
    """Проверяет количество кодов и контрольную сумму строк с окончаниями LF."""
    data = "".join(code + "\n" for code in sorted(codes)).encode("ascii")
    if len(codes) != count or hashlib.sha256(data).hexdigest() != checksum:
        raise ValueError(f"Состав среза изменился. Ожидалось {count} кодов, получено {len(codes)}")
    return data


def extract(source):
    """Отбирает коды городов раздела 2 и сверяет их префиксы с разделом 1."""
    if hashlib.sha256(source.read_bytes()).hexdigest() != CSV_SHA256:
        raise ValueError("SHA-256 исходного CSV отличается от выгрузки Росстата от 01.10.2026")
    municipalities = set()
    cities = set()
    with source.open(encoding="utf-8", newline="") as stream:
        for number, row in enumerate(csv.reader(stream, delimiter=";", strict=True), 1):
            if len(row) != 13 or row[5] not in {"1", "2"}:
                raise ValueError(f"Неверная структура записи {number}")
            for part, length in zip(row[:4], (2, 3, 3, 3)):
                if len(part) != length or not part.isascii() or not part.isdigit():
                    raise ValueError(f"Некорректная часть кода в записи {number}")
            prefix = "".join(row[:3])
            if row[5] == "1":
                municipalities.add(prefix)
            elif row[3] != "000" and row[6].startswith("г "):
                code = prefix + row[3]
                if code in cities:
                    raise ValueError(f"Повтор кода города {code}")
                cities.add(code)

    prefixes = {city[:8] for city in cities}
    if missing := prefixes - municipalities:
        raise ValueError(f"В разделе 1 отсутствуют коды {sorted(missing)}")
    normalized(prefixes, 1128, MUNICIPALITIES_SHA256)
    return normalized(cities, 1232, CITIES_SHA256)


def main():
    """Сравнивает файл с эталоном либо создаёт отдельный файл для обновления."""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("csv", type=Path, help="исходный CSV от 01.10.2026")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--check", type=Path, default=RESOURCE, help="проверяемый файл кодов")
    mode.add_argument("--export", type=Path, help="новый файл для записи эталона")
    args = parser.parse_args()
    try:
        expected = extract(args.csv)
        if args.export:
            with args.export.open("xb") as stream:
                stream.write(expected)
            print(f"Эталон сохранён в {args.export}")
            return
        actual = args.check.read_text(encoding="ascii")
        lines = zip_longest(expected.decode("ascii").splitlines(keepends=True), actual.splitlines(keepends=True))
        for number, (want, got) in enumerate(lines, 1):
            if want != got:
                raise ValueError(f"Строка {number}. Ожидалось {want!r}, получено {got!r}")
    except (OSError, ValueError, csv.Error) as error:
        parser.error(str(error))
    print("Проверены 1 232 города и 1 128 муниципальных образований")


if __name__ == "__main__":
    main()
