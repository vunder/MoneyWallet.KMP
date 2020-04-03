package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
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

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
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
    @BindView(R.id.add_link)
    FloatingActionButton fab;

    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshAddButton();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_links, container, false);

        unbinder = ButterKnife.bind(this, view);

        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        List<LinkInfo> list = new ArrayList<>();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1 && getActivity() != null) {
            ShortcutManager shortcutManager = getActivity().getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                for (ShortcutInfo shortcutInfo : shortcutManager.getDynamicShortcuts()) {
                    Intent intent = shortcutInfo.getIntent();
                    if (intent == null || !intent.getBooleanExtra(LinksHelper.HAS_INFO, false))
                        continue;

                    LinkInfo linkInfo = new LinkInfo();
                    linkInfo.shortText = shortcutInfo.getShortLabel() != null
                            ? shortcutInfo.getShortLabel().toString()
                            : null;
                    linkInfo.longText = shortcutInfo.getLongLabel() != null
                            ? shortcutInfo.getLongLabel().toString()
                            : null;
                    linkInfo.transaction = new Transaction();
                    linkInfo.transaction.setConfirmed(intent.getBooleanExtra(LinksHelper.CONFIRM, false));
                    if (intent.hasExtra(LinksHelper.CATEGORY))
                        linkInfo.transaction.setCategoryId(intent.getIntExtra(LinksHelper.CATEGORY, 0));
                    if (intent.hasExtra(LinksHelper.RECEIVER))
                        linkInfo.transaction.setReceiverId(intent.getIntExtra(LinksHelper.RECEIVER, 0));
                    if (intent.hasExtra(LinksHelper.PROJECT))
                        linkInfo.transaction.setProjectId(intent.getIntExtra(LinksHelper.PROJECT, 0));
                    linkInfo.transaction.setMemo(intent.getStringExtra(LinksHelper.MEMO));
                    linkInfo.transaction.setAmount(BigDecimal.valueOf(intent.getDoubleExtra(LinksHelper.AMOUNT, 0)));
                    linkInfo.transaction.setAccountId(intent.getIntExtra(LinksHelper.ACCOUNT, 0));
                    list.add(linkInfo);
                }
            }
        }
        recyclerView.setAdapter(new LinksAdapter(list));
        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnClick(R.id.add_link)
    void addLinkClick() {
        startActivity(new Intent(getContext(), LinkEditActivity.class));
    }

    private void refreshAddButton() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1 && getActivity() != null) {
            ShortcutManager shortcutManager = getActivity().getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                int staticCount = 0;
                for (ShortcutInfo si : shortcutManager.getManifestShortcuts()) {
                    if (si.isEnabled())
                        ++staticCount;
                }
                fab.setEnabled((shortcutManager.getMaxShortcutCountPerActivity() - staticCount) < shortcutManager.getDynamicShortcuts().size());
                return;
            }
        }

        fab.setEnabled(true);
    }

    class LinkViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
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

        private String shortText;
        private String longText;
        private Transaction transaction;

        private LinkViewHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_link, parent, false));

            ButterKnife.bind(this, itemView);
            itemView.findViewById(R.id.card_view).setOnClickListener(this);
        }

        void bind(String shortText, String longText, Transaction transaction) {
            this.shortText = shortText;
            this.longText = longText;
            this.transaction = transaction;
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

        @Override
        public void onClick(View v) {
            Intent intent = new Intent(getContext(), LinkEditActivity.class);
            LinksHelper.setData(intent, transaction);
            intent.putExtra(LinksHelper.SHORT_TITLE, shortText);
            intent.putExtra(LinksHelper.LONG_TITLE, longText);
            startActivity(intent);
        }
    }

    private class LinksAdapter extends RecyclerView.Adapter<LinkViewHolder> {
        private List<LinkInfo> items;

        LinksAdapter(List<LinkInfo> list) {
            this.items = list;
        }

        @NonNull
        @Override
        public LinkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new LinkViewHolder(layoutInflater, parent);
        }

        @Override
        public void onBindViewHolder(@NonNull LinkViewHolder holder, int position) {
            LinkInfo linkInfo = items.get(position);
            holder.bind(linkInfo.shortText, linkInfo.longText, linkInfo.transaction);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
