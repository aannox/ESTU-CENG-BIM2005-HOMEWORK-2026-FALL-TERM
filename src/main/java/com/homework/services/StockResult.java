package com.homework.services;

import com.homework.entities.StockMovement;

public record StockResult(StockMovement movement, int newStock, boolean lowStock) {}
