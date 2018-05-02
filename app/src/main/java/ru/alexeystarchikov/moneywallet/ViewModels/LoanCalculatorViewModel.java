package ru.alexeystarchikov.moneywallet.ViewModels;

import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

public class LoanCalculatorViewModel extends ViewModel {

    @Inject
    LoanCalculatorViewModel() {
    }

    public class LoanData {
        LoanData(int period, Date date, double percents, double left, double balance, double amount) {
            this.Period = period;
            this.Date = date;
            this.Percents = percents;
            this.AmountLeft = left;
            this.Balance = balance;
            this.Amount = amount;
        }
        public int Period;
        public Date Date;
        public double Percents;
        public double AmountLeft;

        public double Balance;
        public double Amount;
    }

    private double amount;
    private double percent;
    private int months;
    private double payment;
    private double price;
    private List<LoanData> chartData = new ArrayList<>();
    private MutableLiveData<Double> paymentLiveData = new MutableLiveData<>();
    private MutableLiveData<Double> priceLiveData = new MutableLiveData<>();
    private MutableLiveData<List<LoanData>> chartLiveData = new MutableLiveData<>();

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

    public LiveData<Double> payment() {
        return paymentLiveData;
    }

    public double getPrice() {
        return price;
    }

    public LiveData<Double> price() {
        return priceLiveData;
    }

    public List<LoanData> getChartData() {
        return chartData;
    }

    public LiveData<List<LoanData>> chartData() {
        return chartLiveData;
    }

    private void calculate() {
        payment = 0;
        price = 0;
        chartData.clear();
        if (months > 0 && percent > 0) {
            double percentPerMonth = this.percent / 100d / 12d;
            double power = Math.pow(1 + percentPerMonth, months);
            payment = this.amount * (percentPerMonth +  percentPerMonth / (power - 1));
            price = months * payment - this.amount;
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.add(Calendar.DATE, calendar.get(Calendar.DAY_OF_MONTH) - 1);
            double left = this.amount;
            for (int i = 0; i < months; ++i) {
                double balance = (months - i - 1) * payment;
                double amount = (i + 1) * payment;
                double percent = left * this.percent / 100d / 12d;
                chartData.add(new LoanData(i, calendar.getTime(), percent, left, balance, amount));
                calendar.add(Calendar.DATE, 1);
                left = left + percent - this.payment;
            }
        }
        paymentLiveData.postValue(payment);
        priceLiveData.postValue(price);
        chartLiveData.postValue(chartData);
    }

}
