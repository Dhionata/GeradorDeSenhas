package domain.model

enum class PasswordType(
    val description: String,
    val categories: Set<CharacterCategory>,
) {
    LETTERS(
        description = "Letras",
        categories = setOf(CharacterCategory.LETTERS),
    ),
    NUMBERS(
        description = "Números",
        categories = setOf(CharacterCategory.NUMBERS),
    ),
    LETTERS_ACCENTS(
        description = "Letras e Acentos",
        categories = setOf(CharacterCategory.LETTERS, CharacterCategory.ACCENTS),
    ),
    LETTERS_NUMBERS(
        description = "Letras e Números",
        categories = setOf(CharacterCategory.LETTERS, CharacterCategory.NUMBERS),
    ),
    LETTERS_NUMBERS_ACCENTS(
        description = "Letras, Números e Acentos",
        categories = setOf(CharacterCategory.LETTERS, CharacterCategory.NUMBERS, CharacterCategory.ACCENTS),
    ),
    LETTERS_NUMBERS_SPECIALS(
        description = "Letras, Números e Especiais",
        categories = setOf(CharacterCategory.LETTERS, CharacterCategory.NUMBERS, CharacterCategory.SPECIALS),
    ),
    LETTERS_NUMBERS_ACCENTS_SPECIALS(
        description = "Letras, Números, Acentos e Especiais",
        categories = setOf(
            CharacterCategory.LETTERS,
            CharacterCategory.NUMBERS,
            CharacterCategory.ACCENTS,
            CharacterCategory.SPECIALS,
        ),
    ),
    ALL_MIXED(
        description = "Tudo Misturado (Incluindo Unicode)",
        categories = setOf(
            CharacterCategory.LETTERS,
            CharacterCategory.NUMBERS,
            CharacterCategory.ACCENTS,
            CharacterCategory.SPECIALS,
            CharacterCategory.UNICODE,
        ),
    ),
}
