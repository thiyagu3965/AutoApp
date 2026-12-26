package com.indiamileage.tracker.car

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CarAppEntryPoint {
    fun carModeDataHelper(): CarModeDataHelper
}
