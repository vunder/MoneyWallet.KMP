package ru.alexeystarchikov.moneywallet.AccountsWidget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;

public class AccountsAdapter extends ArrayAdapter<Account> {
    private final Map<Integer, Currency> currencies = new HashMap<>();

    public AccountsAdapter(Context context, Account[] values, Currency[] currencies) {
        super(context, -1, values);
        for (Currency currency : currencies) {
            this.currencies.put(currency.getId(), currency);
        }
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        LayoutInflater inflater = (LayoutInflater) getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        if (inflater == null)
            return super.getView(position, convertView, parent);
        @SuppressLint("ViewHolder") View rowView = inflater.inflate(R.layout.accounts_balance_widget_item, parent, false);
        ImageView imageView = rowView.findViewById(R.id.account_image);
        TextView nameTextView = rowView.findViewById(R.id.account_name);
        TextView balanceTextView = rowView.findViewById(R.id.account_balance);

        updateImage(position, imageView);
        Account account = getItem(position);
        if (account != null) {
            nameTextView.setText(account.getName());
            Currency currency = currencies.get(account.getCurrencyId());
            if (currency != null)
                balanceTextView.setText(
                        currency.amountToText(account.getBalance() != null
                                ? account.getBalance()
                                : BigDecimal.ZERO)
                );
        }

        return rowView;
    }

    private void updateImage(int position, ImageView imageView) {
        Account account = getItem(position);
        if (account == null) {
            imageView.setVisibility(View.GONE);
            return;
        }
        byte[] bytes = account.getImage();
        if (bytes != null) {
            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            imageView.setImageBitmap(bmp);
        } else {
            switch (account.getType()) {
                case BankAccount:
                    imageView.setImageResource(R.drawable.account_type_bankaccount);
                    break;
                case Cash:
                    imageView.setImageResource(R.drawable.account_type_cash);
                    break;
                case Credit:
                    imageView.setImageResource(R.drawable.account_type_bankloan);
                    break;
                case CreditCard:
                case DebitCard:
                    imageView.setImageResource(R.drawable.account_type_card);
                    break;
                case Investments:
                    imageView.setImageResource(R.drawable.account_type_investments);
                    break;
                case Loan:
                    imageView.setImageResource(R.drawable.account_type_loan);
                    break;
                case Other:
                    imageView.setImageResource(R.drawable.account_type_other);
                    break;
                default:
                    imageView.setImageResource(android.R.color.transparent);
                    break;
            }
        }
    }
}
