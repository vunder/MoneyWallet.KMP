package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.preference.PreferenceManager;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.AccountDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountsGroup;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountsGroupsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
        implements StickyHeaderHandler {

    private MoneyWalletDatabase mDatabase;
    private List<ListItem> mItems = new ArrayList<>();
    private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
    private Currency mMainCurrency;
    private int mPosition;

    public int getPosition() {
        return mPosition;
    }

    public void setPosition(int value) {
        mPosition = value;
    }

    Account getAccount(int position) {
        ListItem item = mItems.get(position);
        if (!item.IsHeader) {
            return ((AccountItem) item).Account;
        }
        return null;
    }

    AccountsGroupsAdapter(MoneyWalletDatabase database, List<AccountsGroup> groups) {
        mDatabase = database;
        if (groups != null) {
            setItems(groups);
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        RecyclerView.ViewHolder viewHolder = viewType == 0
                ? new GroupHolder(layoutInflater, parent)
                : new AccountHolder(layoutInflater, parent);
        viewHolder.itemView.setOnLongClickListener(v -> {
            setPosition(viewHolder.getAdapterPosition());
            return false;
        });

        return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (mItems.get(position).IsHeader) {
            ((GroupHolder) holder).bind((HeaderItem) mItems.get(position), mMainCurrency);
        } else {
            ((AccountHolder) holder).bind((AccountItem) mItems.get(position));
        }
    }

    @Override
    public int getItemViewType(int position) {
        ListItem item = mItems.get(position);
        return item.IsHeader ? 0 : 1;
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @Override
    public List<?> getAdapterData() {
        return mItems;
    }

    void setItems(List<AccountsGroup> items) {
        mMainCurrency = mDatabase.getCurrencyDao().getMainCurrency();
        if (mMainCurrency != null) {
            mCurrencies.put(mMainCurrency.getId(), mMainCurrency);
        }
        mItems.clear();
        AccountDao dao = mDatabase.getAccountDao();
        for (AccountsGroup group : items) {
            HeaderItem item = new HeaderItem(group);
            mItems.add(item);
            BigDecimal balance = BigDecimal.ZERO;
            for (Account account : dao.getGroupAccounts(group.getId())) {
                Currency currency = mCurrencies.get(account.getCurrencyId());
                if (currency == null) {
                    currency = mDatabase.getCurrencyDao().get(account.getCurrencyId());
                    mCurrencies.put(currency.getId(), currency);
                }
                CurrencyRate currencyRate = mDatabase.getCurrencyDao().getRate(currency.getId());
                double rate = currency.isMain() || currencyRate == null
                        ? 1d
                        : currencyRate.getRate();
                balance = balance.add(account.getBalance() != null
                        ? account.getBalance().multiply(BigDecimal.valueOf(rate))
                        : BigDecimal.valueOf(dao.getBalance(account.getId()) * rate)
                );
                mItems.add(new AccountItem(account, currency));
            }
            item.Amount = balance;
        }
    }

    private class ListItem {
        boolean IsHeader;
    }

    private class HeaderItem extends ListItem implements StickyHeader {
        private AccountsGroup Group;
        public BigDecimal Amount;

        private HeaderItem(AccountsGroup group) {
            Group = group;
            Amount = BigDecimal.ZERO;
            IsHeader = true;
        }
    }

    private class AccountItem extends ListItem {
        Account Account;
        Currency Currency;

        private AccountItem(Account account, Currency currency) {
            Account = account;
            Currency = currency;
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
            itemView.findViewById(R.id.accounts_group_edit).setOnClickListener(v -> {
                Intent accountGroupEditIntent = AccountGroupEditActivity.newIntent(v.getContext(), mItem.Group.getId());
                v.getContext().startActivity(accountGroupEditIntent);
            });
            itemView.findViewById(R.id.accounts_group_delete).setOnClickListener(v ->
                    new AlertDialog.Builder(v.getContext())
                            .setTitle(R.string.account_group_delete_title)
                            .setMessage(v.getContext().getString(R.string.account_group_delete_message, mItem.Group.getName()))
                            .setCancelable(true)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.account_group_delete_button_yes, (dialogInterface, what) -> {
                                mDatabase.getAccountDao().remove(mItem.Group);
                                int position = getAdapterPosition();
                                int endPosition = position + 1;
                                while (endPosition < mItems.size() && !mItems.get(endPosition).IsHeader) {
                                    ++endPosition;
                                }
                                notifyItemRangeRemoved(position, endPosition - position);
                            })
                            .show());
        }

        public void bind(HeaderItem item, Currency currency) {
            mItem = item;
            mTitleTextView.setText(mItem.Group.getName());
            mAmountTextView.setText(
                    currency != null
                            ? currency.amountToText(mItem.Amount)
                            : mItem.Amount.toString()
            );
        }
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {
        private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mTypeTextView;
        private TextView mStatusTextView;
        private TextView mBalanceTextView;
        private Account mAccount;
        private Currency mCurrency;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_name);
            mTypeTextView = itemView.findViewById(R.id.account_type);
            mStatusTextView = itemView.findViewById(R.id.account_closed);
            mBalanceTextView = itemView.findViewById(R.id.account_balance);
        }

        public void bind(AccountItem accountItem) {
            mAccount = accountItem.Account;
            mCurrency = accountItem.Currency;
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
            if (mAccount.getBalance() != null) {
                mAccount.setBalance(
                        BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(mAccount.getId()))
                );
                mDatabase.getAccountDao().update(mAccount);
            }
            mBalanceTextView.setText(mCurrency.amountToText(mAccount.getBalance()));
            Context context = this.itemView.getContext();
            if (context != null) {
                if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                    mBalanceTextView.setTextColor(context.getColor(R.color.accountNegativeBalance));
                } else {
                    mBalanceTextView.setTextColor(context.getColor(R.color.accountPositiveBalance));
                }
            }
        }

        @Override
        public void onClick(View view) {
            if (itemView.getContext() != null) {
                //updating last used account
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(itemView.getContext().getApplicationContext());
                preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, mAccount.getId()).apply();
                //launching account details
                Intent intent = AccountDetailsActivity.newIntent(itemView.getContext(), mAccount.getId());
                itemView.getContext().startActivity(intent);
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            Activity activity = (Activity) itemView.getContext();
            if (activity != null) {
                MenuInflater inflater = activity.getMenuInflater();
                inflater.inflate(R.menu.context_menu_account_item, contextMenu);
            }
        }
    }
}
