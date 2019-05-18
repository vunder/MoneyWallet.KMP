package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;

public class AccountsGroupsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
        implements StickyHeaderHandler {

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return null;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

    }

    @Override
    public int getItemCount() {
        return 0;
    }

    @Override
    public List<?> getAdapterData() {
        return null;
    }

    private class ListItem {
        boolean IsHeader;
    }

    private class HeaderItem extends ListItem implements StickyHeader {
        private String GroupTitle;
        public BigDecimal Amount;

        private HeaderItem(String title, BigDecimal amount) {
            GroupTitle = title;
            Amount = amount;
            IsHeader = true;
        }
    }

    private class AccountItem extends ListItem {
        Account Account;

        private AccountItem(Account account) {
            Account = account;
        }
    }

    private class GroupHolder extends RecyclerView.ViewHolder {
        private TextView mTitleTextView;
        private TextView mAmountTextView;
        private HeaderItem mItem;

        private GroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_accounts_group_header, parent, false));

            mTitleTextView = itemView.findViewById(R.id.accounts_group_title);
            mAmountTextView = itemView.findViewById(R.id.accounts_group_amount);
        }

        public void bind(HeaderItem item, Currency currency) {
            mItem = item;
            mTitleTextView.setText(mItem.GroupTitle);
            mAmountTextView.setText(currency.amountToText(mItem.Amount));
        }
    }

    private class AccountHolder extends RecyclerView.ViewHolder {
        private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mTypeTextView;
        private TextView mStatusTextView;
        private TextView mBalanceTextView;
        private Account mAccount;
        private Currency mCurrency;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account, parent, false));

//            itemView.setOnClickListener(this);
//            itemView.setOnCreateContextMenuListener(this);
            mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_name);
            mTypeTextView = itemView.findViewById(R.id.account_type);
            mStatusTextView = itemView.findViewById(R.id.account_closed);
            mBalanceTextView = itemView.findViewById(R.id.account_balance);
        }

        public void bind(Account account, Currency currency, Context context) {
            mAccount = account;
            mCurrency = currency;
            if (mAccount.hasImage() && mAccount.getImage() != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
                        mAccount.getImage().length);
                mImageView.setImageBitmap(bmp);
            } else {
                switch (mAccount.getType()) {
                    case BankAccount:
                        mImageView.setImageResource(R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        mImageView.setImageResource(R.drawable.account_type_cash);
                        break;
                    case Credit:
                        mImageView.setImageResource(R.drawable.account_type_bankload);
                        break;
                    case CreditCard:
                        mImageView.setImageResource(R.drawable.account_type_creditcard);
                        break;
                    case DebitCard:
                        mImageView.setImageResource(R.drawable.account_type_debitcard);
                        break;
                    case Investments:
                        mImageView.setImageResource(R.drawable.account_type_investments);
                        break;
                    case Loan:
                        mImageView.setImageResource(R.drawable.account_type_loan);
                        break;
                    case Other:
                        mImageView.setImageResource(R.drawable.account_type_other);
                        break;
                    default:
                        mImageView.setImageResource(android.R.color.transparent);
                        break;
                }
            }
            mStatusTextView.setVisibility(mAccount.isOpen() ? View.GONE : View.VISIBLE);
            mNameTextView.setText(mAccount.getName());
//            if (mAccount.getBalance() == null) {
//                mAccount.setBalance(BigDecimal.valueOf(
//                        mDatabase.getAccountDao().getBalance(mAccount.getId())
//                ));
//            }
            switch (mAccount.getType()) {
                case BankAccount:
                    mTypeTextView.setText(R.string.account_type_bankaccount);
                    break;
                case Cash:
                    mTypeTextView.setText(R.string.account_type_cash);
                    break;
                case Credit:
                    mTypeTextView.setText(R.string.account_type_credit);
                    break;
                case CreditCard:
                    mTypeTextView.setText(R.string.account_type_creditcard);
                    break;
                case DebitCard:
                    mTypeTextView.setText(R.string.account_type_debitcard);
                    break;
                case Investments:
                    mTypeTextView.setText(R.string.account_type_investments);
                    break;
                case Loan:
                    mTypeTextView.setText(R.string.account_type_loan);
                    break;
                case Other:
                    mTypeTextView.setText(R.string.account_type_other);
            }
            mBalanceTextView.setText(mCurrency.amountToText(mAccount.getBalance()));
            if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                mBalanceTextView.setTextColor(context.getColor(R.color.accountNegativeBalance));
            } else {
                mBalanceTextView.setTextColor(context.getColor(R.color.accountPositiveBalance));
            }
        }
    }
}
