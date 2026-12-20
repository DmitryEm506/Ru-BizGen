package ru.eda.plgn.bizgen.core.generator

/** Строковый генератор с конечным справочником готовых значений. */
interface DictionaryGenerator : GeneratorStr {

  /** Неизменяемый список всех различных строк в формате буфера обмена. */
  val distinctValues: List<String>
}
