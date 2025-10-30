package ru.alexeystarchikov.moneywallet.dao.worklog

interface IWorkDatabase {
    val workDao: WorkDao
    val worklogDao: WorklogDao
}