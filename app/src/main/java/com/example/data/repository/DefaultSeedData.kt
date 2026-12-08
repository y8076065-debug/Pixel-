package com.example.data.repository

import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ClassificationEntity
import com.example.domain.model.ClassificationKind

object DefaultSeedData {
  val defaultClassifications =
    listOf(
      ClassificationEntity(name = "Productive", kind = ClassificationKind.PRODUCTIVE, isDefault = true),
      ClassificationEntity(name = "Leisure", kind = ClassificationKind.LEISURE, isDefault = true),
      ClassificationEntity(name = "Exercise", kind = ClassificationKind.EXERCISE, isDefault = true),
      ClassificationEntity(
        name = "Personal care",
        kind = ClassificationKind.PERSONAL_CARE,
        isDefault = true,
      ),
      ClassificationEntity(name = "Other", kind = ClassificationKind.OTHER, isDefault = true),
    )

  val defaultCategories =
    listOf(
      CategoryEntity(
        name = "Learning",
        colorHex = "#BDA8E8",
        iconKey = "code",
        defaultClassificationName = "Productive",
        defaultClassificationKind = ClassificationKind.PRODUCTIVE,
        isDefault = true,
        sortOrder = 0,
      ),
      CategoryEntity(
        name = "Work",
        colorHex = "#B6D2EF",
        iconKey = "laptop",
        defaultClassificationName = "Productive",
        defaultClassificationKind = ClassificationKind.PRODUCTIVE,
        isDefault = true,
        sortOrder = 1,
      ),
      CategoryEntity(
        name = "Fitness",
        colorHex = "#F2B99E",
        iconKey = "fitness",
        defaultClassificationName = "Exercise",
        defaultClassificationKind = ClassificationKind.EXERCISE,
        isDefault = true,
        sortOrder = 2,
      ),
      CategoryEntity(
        name = "Gaming",
        colorHex = "#F0BFD2",
        iconKey = "gaming",
        defaultClassificationName = "Leisure",
        defaultClassificationKind = ClassificationKind.LEISURE,
        isDefault = true,
        sortOrder = 3,
      ),
      CategoryEntity(
        name = "Personal",
        colorHex = "#F3D49B",
        iconKey = "mindful",
        defaultClassificationName = "Personal care",
        defaultClassificationKind = ClassificationKind.PERSONAL_CARE,
        isDefault = true,
        sortOrder = 4,
      ),
      CategoryEntity(
        name = "Leisure",
        colorHex = "#F5CCD9",
        iconKey = "cafe",
        defaultClassificationName = "Leisure",
        defaultClassificationKind = ClassificationKind.LEISURE,
        isDefault = true,
        sortOrder = 5,
      ),
      CategoryEntity(
        name = "Reading",
        colorHex = "#D6C5F0",
        iconKey = "book",
        defaultClassificationName = "Leisure",
        defaultClassificationKind = ClassificationKind.LEISURE,
        isDefault = true,
        sortOrder = 6,
      ),
      CategoryEntity(
        name = "Custom",
        colorHex = "#F6E2C8",
        iconKey = "palette",
        defaultClassificationName = "Other",
        defaultClassificationKind = ClassificationKind.OTHER,
        isDefault = true,
        sortOrder = 7,
      ),
    )
}
