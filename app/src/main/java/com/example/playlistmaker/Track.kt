package com.example.playlistmaker

data class Track (
    val trackName: String, // Название композиции
    val artistName: String, // Имя исполнителя
    val trackTimeMillis: String, // Продолжительность трека
    val artworkUrl100: String, // Ссылка на изображение обложки
    val trackId: String, // Идентификатор трека
    val releaseDate: String, // Год создания трека
    val primaryGenreName: String, // Жанр трека
    val country: String, // Страна производства
    val collectionName: String, // Страна производства
    val previewUrl: String // параметр iTunes Search API передаёт ссылку на отрывок трека
)