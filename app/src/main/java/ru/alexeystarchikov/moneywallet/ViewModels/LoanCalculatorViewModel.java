package ru.alexeystarchikov.moneywallet.ViewModels;

import android.arch.lifecycle.ViewModel;

public class LoanCalculatorViewModel extends ViewModel {

    private double amount;
    private double percent;
    private int months;
    private double payment;
    private double price;

    public void setLoadAmount(double value) {
        amount = value;
        calculate();
    }

    public void setYearlyPercent(double value) {
        percent = value;
        calculate();
    }

    public void setMonths(int value) {
        months = value;
        calculate();
    }

    public double getPayment() {
        return payment;
    }

    public double getPrice() {
        return price;
    }

    private void calculate() {
        payment = 0;
        price = 0;
        if (months > 0 && percent > 0) {
            double percentPerMonth = this.percent / 100d / 12d;
            double power = Math.pow(1 + percentPerMonth, months);
            payment = this.amount * (percentPerMonth * power / (power - 1));
            price = months * payment - this.amount;
        }
    }

}
