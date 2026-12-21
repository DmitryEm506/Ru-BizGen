package ru.eda.plgn.bizgen.core.utils

/** Записывает неотрицательное число цифрами ASCII, дополняя слева нулями до [width] знаков. */
internal fun Int.paddedDigits(width: Int): String = toString().padStart(width, '0')
