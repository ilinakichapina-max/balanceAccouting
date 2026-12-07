package com.finance.models;

import java.util.HashMap;
import java.util.Map;

public class Wallet {
    public Map<String, Category> categories = new HashMap<>();
    public double totalIncome = 0.0;
    public double totalExpense = 0.0;
}