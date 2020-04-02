package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;

public class LinksFragment extends Fragment {
    public static LinksFragment newInstance() {
        LinksFragment fragment = new LinksFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase database;

    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_links, container, false);

        unbinder = ButterKnife.bind(this, view);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(new Adapter(Collections.nCopies(10, 10)));
        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    class VH extends RecyclerView.ViewHolder {
        @BindView(R.id.short_text)
        TextView shortTextView;
        @BindView(R.id.long_text)
        TextView longTextView;
        @BindView(R.id.icon_type)
        ImageView iconImageView;
        @BindView(R.id.icon_confirm)
        ImageView confirmImageView;
        @BindView(R.id.category)
        TextView categoryTextView;
        @BindView(R.id.receiver)
        TextView receiverTextView;
        @BindView(R.id.project)
        TextView projectTextView;
        @BindView(R.id.memo)
        TextView memoTextView;
        @BindView(R.id.amount)
        TextView amountTextView;
        @BindView(R.id.account_name)
        TextView accountTextView;

        private VH(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_link, parent, false));

            ButterKnife.bind(this, itemView);
        }

        void bind(String shortText, String longText, Transaction transaction) {
            shortTextView.setText(shortText);
            longTextView.setText(longText);
            if (transaction.getOtherTransactionId() != null) {
                iconImageView.setImageResource(R.drawable.ic_arrow_transfer_24dp);
            } else if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                iconImageView.setImageResource(R.drawable.ic_arrow_income_24dp);
            } else {
                iconImageView.setImageResource(R.drawable.ic_arrow_expense_24dp);
            }
            confirmImageView.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            Category category = database.getCategoryDao().get(transaction.getCategoryId());
            if (category != null) {
                categoryTextView.setVisibility(View.VISIBLE);
                categoryTextView.setText(category.getFullName());
            } else {
                categoryTextView.setVisibility(View.GONE);
            }
            Receiver receiver = database.getReceiverDao().get(transaction.getReceiverId());
            if (receiver != null) {
                receiverTextView.setVisibility(View.VISIBLE);
                receiverTextView.setText(receiver.getName());
            } else {
                receiverTextView.setVisibility(View.GONE);
            }
            Project project = database.getProjectDao().get(transaction.getProjectId());
            if (project != null) {
                projectTextView.setVisibility(View.VISIBLE);
                projectTextView.setText(project.getName());
            } else {
                projectTextView.setVisibility(View.GONE);
            }
            String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memoTextView.setVisibility(View.VISIBLE);
                memoTextView.setText(memo);
            } else {
                memoTextView.setVisibility(View.GONE);
            }
            Currency currency = database.getCurrencyDao().getForAccount(transaction.getAccountId());
            if (currency != null) {
                amountTextView.setText(currency.amountToText(transaction.getAmount()));
            }
            Account account = database.getAccountDao().get(transaction.getAccountId());
            if (account != null) {
                accountTextView.setText(account.getName());
            }
        }
    }

    private class Adapter extends RecyclerView.Adapter<VH> {
        private List<Transaction> items;

        Adapter(List<Integer> list) {
            this.items = database.getTransactionDao().getLast10();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new VH(layoutInflater, parent);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            holder.bind("Short " + items.get(position).getId(), "Long title " + items.get(position).getId(), items.get(position));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
