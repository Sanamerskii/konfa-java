#!/bin/sh
set -eu

classpath=$1
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT

run() {
    java -cp "$classpath" config.Main
}

check() {
    name=$1
    expected=$2
    run >"$scratch/out" 2>"$scratch/err"
    printf '%s\n' "$expected" >"$scratch/expected"
    if [ -s "$scratch/err" ] || ! diff -u "$scratch/expected" "$scratch/out"; then
        printf 'Ошибка теста «%s».\n' "$name" >&2
        cat "$scratch/err" >&2
        exit 1
    fi
}

reject() {
    name=$1
    message=$2
    if run >"$scratch/out" 2>"$scratch/err"; then
        printf 'Тест «%s» ожидал ошибку.\n' "$name" >&2
        exit 1
    fi
    if [ -s "$scratch/out" ] || ! grep -Fq "$message" "$scratch/err"; then
        printf 'Неверная диагностика в тесте «%s».\n' "$name" >&2
        cat "$scratch/out" "$scratch/err" >&2
        exit 1
    fi
}

check 'Литералы, комментарии и вложенные массивы' '[5, "Привет #}", ["", 0], []]' <<'INPUT'
{# Многострочный
   комментарий #}
[0b101; "Привет #}"; [{# пропустить #} ""; 0B0]; []]
INPUT

check 'Константы всех типов и вложенные вычисления' '[8, "Цех", [3, ["Цех", "A"]], "🙂", 3]' <<'INPUT'
0b11 -> base
"Цех" -> name
[?{base}; [?{name}; ?{chr(60 + 0B101)}]] -> data
?{base + 0b1} -> next
[?{next * ?{3 - 1}}; ?{name}; ?{data}; ?{chr(128578)}; ?{?{base}}]
INPUT

check 'Приоритет, ассоциативность и целочисленное деление' '[14, 20, 2, 5, -2, 7]' <<'INPUT'
0b111 -> chr
?{2 + 3 * 4}
?{(2 + 3) * 4}
?{12 / 3 / 2}
?{10 - 3 - 2}
?{(0 - 5) / 2}
?{chr}
INPUT

check 'Одна строка и её экранирование' '"a\"b\\c\n\r\t"' <<'INPUT'
"a\"b\\c\n\r\t"
INPUT

check 'Пустой вывод при одних объявлениях' 'null' <<'INPUT'
0b1 -> number
INPUT

check 'Длинное двоичное число' '18446744073709551616' <<'INPUT'
0b10000000000000000000000000000000000000000000000000000000000000000
INPUT

check 'Управляющий символ в YAML' '"\u0000"' <<'INPUT'
?{chr(0)}
INPUT

reject 'Неверное двоичное число' 'синтаксическая ошибка' <<'INPUT'
[0b102]
INPUT

reject 'Десятичный литерал вне выражения' 'синтаксическая ошибка' <<'INPUT'
101
INPUT

reject 'Недопустимое имя' 'синтаксическая ошибка' <<'INPUT'
0b1 -> Base
INPUT

reject 'Незакрытые массив и комментарий' 'Строка 2, столбец 2: синтаксическая ошибка' <<'INPUT'
[0b1;
 {# комментарий
INPUT

reject 'Незакрытая строка' 'синтаксическая ошибка' <<'INPUT'
"строка
INPUT

reject 'Отсутствует разделитель' 'синтаксическая ошибка' <<'INPUT'
[0b1 0b0]
INPUT

reject 'Неполное выражение' 'синтаксическая ошибка' <<'INPUT'
?{1 +}
INPUT

reject 'Неизвестная константа' 'неизвестная константа missing' <<'INPUT'
0b1
?{missing + 1}
INPUT

reject 'Повторное объявление' 'повторное объявление константы x' <<'INPUT'
0b1 -> x
0b0 -> x
INPUT

reject 'Деление на ноль' 'деление на ноль' <<'INPUT'
?{8 / (2 - 2)}
INPUT

reject 'Арифметика со строкой' 'операция требует целого числа' <<'INPUT'
"текст" -> name
?{name + 1}
INPUT

reject 'Суррогат Unicode' 'chr ожидает код символа Unicode' <<'INPUT'
?{chr(55296)}
INPUT

reject 'Число за пределами Unicode' 'chr ожидает код символа Unicode' <<'INPUT'
?{chr(1114112)}
INPUT

printf 'Все тесты прошли.\n'
