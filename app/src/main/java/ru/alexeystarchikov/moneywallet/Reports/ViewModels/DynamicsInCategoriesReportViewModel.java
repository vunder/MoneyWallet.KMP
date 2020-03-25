package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class DynamicsInCategoriesReportViewModel extends CustomReportViewModel {

    @Inject
    DynamicsInCategoriesReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Categories
        int[] categoryIds = configuration.getCategories();
        if (categoryIds == null)
            return;

        List<Category> categories = new ArrayList<>();
        for (int categoryId : categoryIds) {
            Category category = database.getCategoryDao().get(categoryId);
            if (category != null) {
                categories.add(category);
            }
        }
        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Currency
        int currencyId = configuration.getCurrencyId();
        Currency currency = currencyId > -1
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();


        List<ChartItem> items = new ArrayList<>();
        double total = dates[1].getTime() - dates[0].getTime();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(dates[0]);
        DateFormat sdf = SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault());
        switch (getFrequency()) {
            case Day:
            case Week:
                sdf = new SimpleDateFormat("d MMMM", Locale.getDefault());
                break;
            case Month:
                sdf = new SimpleDateFormat("MMM yy", Locale.getDefault());
                break;
            case Year:
                sdf = new SimpleDateFormat("yyyy", Locale.getDefault());
                break;
        }
        while (dates[0].compareTo(dates[1]) < 0) {
            switch (getFrequency()) {
                case Day:
                    calendar.add(Calendar.DATE, 1);
                    break;
                case Week:
                    calendar.add(Calendar.DATE, 7);
                    break;
                case Month:
                    calendar.add(Calendar.MONTH, 1);
                    break;
                case Year:
                    calendar.add(Calendar.YEAR, 1);
                    break;
            }
            Date date = calendar.getTime();

            progressData.postValue(100 - (int)((dates[1].getTime() - date.getTime()) / total * 100));

            dates[0] = date;
        }
        reportItemsData.postValue(items);

        //Calculating total value
        BigDecimal totalValue = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); ++i) {
            totalValue = totalValue.add(items.get(i).Value);
        }
        updateTotalValueText(currency.amountToText(totalValue));
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.SeveralCategories, ReportSettings.IncludeSubcategories,
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

    @Override
    public boolean hasBarView() {
        return true;
    }
}
