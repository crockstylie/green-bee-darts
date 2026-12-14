package fr.antoinehory.greenbeedarts.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Favori nommé de configuration de règles (Standard ou Custom).
 */
@Entity(tableName = "rules_favorites")
data class RulesFavoriteEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sessionType: String,
    val mode: String,
    val rulesJson: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val isDeleted: Boolean = false,
)
