package ru.alexeystarchikov.moneywallet.preferences.csvImport

enum class CsvImportState {
    /**
     * Welcome screen and "select file" button
     */
    WelcomeAndFileSelect,

    /**
     * Configure import parameters like date/time and decimal formats
     */
    FileParameters,

    /**
     * Define new accounts or match them to existing one
     */
    AccountSettings,

    /**
     * Data import stage
     */
    ImportProgress,

    /**
     * Import finished successfully or with error
     */
    Finish
}
