package ru.alexeystarchikov.moneywallet.Preferences;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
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
import ru.alexeystarchikov.moneywallet.databinding.ListItemLinkBinding;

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
    private LinksAdapter adapter;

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
        refreshList();
        refreshAddButton();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_links, container, false);

        unbinder = ButterKnife.bind(this, view);

        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        adapter = new LinksAdapter();
        recyclerView.setAdapter(adapter);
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

    private void refreshList() {
        List<LinkInfo> list = new ArrayList<>();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1 && getActivity() != null) {
            ShortcutManager shortcutManager = getActivity().getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                for (ShortcutInfo shortcutInfo : shortcutManager.getDynamicShortcuts()) {
                    Intent intent = shortcutInfo.getIntent();
                    if (intent == null || !LinksHelper.hasData(intent.getExtras()))
                        continue;

                    LinkInfo linkInfo = new LinkInfo(
                            shortcutInfo.getId(),
                            shortcutInfo.getShortLabel() != null
                                    ? shortcutInfo.getShortLabel().toString()
                                    : null,
                            shortcutInfo.getLongLabel() != null
                                    ? shortcutInfo.getLongLabel().toString()
                                    : null
                    );
                    linkInfo.transaction = new Transaction();
                    Bundle bundle = intent.getExtras();
                    if (bundle != null) {
                        linkInfo.transaction.setConfirmed(LinksHelper.getConfirmed(bundle));
                        linkInfo.transaction.setCategoryId(LinksHelper.getCategoryId(bundle));
                        linkInfo.transaction.setReceiverId(LinksHelper.getReceiverId(bundle));
                        linkInfo.transaction.setProjectId(LinksHelper.getProjectId(bundle));
                        linkInfo.transaction.setMemo(LinksHelper.getMemo(bundle));
                        linkInfo.transaction.setAmount(LinksHelper.getAmount(bundle));
                        linkInfo.transaction.setAccountId(LinksHelper.getAccountId(bundle));
                    }
                    list.add(linkInfo);
                }
            }
        }
        adapter.setItems(list);
    }

    @SuppressLint("RestrictedApi")
    private void refreshAddButton() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1 && getActivity() != null) {
            ShortcutManager shortcutManager = getActivity().getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                int staticCount = 0;
                for (ShortcutInfo si : shortcutManager.getManifestShortcuts()) {
                    if (si.isEnabled())
                        ++staticCount;
                }
                fab.setVisibility((shortcutManager.getMaxShortcutCountPerActivity() - staticCount) > shortcutManager.getDynamicShortcuts().size()
                        ? View.VISIBLE
                        : View.GONE);
                return;
            }
        }

        fab.setVisibility(View.VISIBLE);
    }

    class LinkViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private ListItemLinkBinding binding;
        private String id;
        private String shortText;
        private String longText;
        private Transaction transaction;

        private LinkViewHolder(ListItemLinkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.cardView.setOnClickListener(this);
            binding.linkDelete.setOnClickListener(v -> {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N_MR1)
                    return;
                Activity activity = getActivity();
                if (activity == null)
                    return;

                new AlertDialog.Builder(activity)
                        .setTitle(R.string.prefs_links_remove_title)
                        .setMessage(getString(R.string.prefs_links_remove_message, shortText))
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.budget_delete, (di, w) -> {
                            ShortcutManager shortcutManager = activity.getSystemService(ShortcutManager.class);
                            if (shortcutManager == null)
                                return;
                            List<ShortcutInfo> links = shortcutManager.getDynamicShortcuts();
                            //Finding existing index
                            int index = -1;
                            for (int i = 0; i < links.size(); ++i) {
                                if (links.get(i).getId().equals(id)) {
                                    index = i;
                                    break;
                                }
                            }
                            if (index >= 0) {
                                links.remove(index);
                                shortcutManager.removeAllDynamicShortcuts();
                                shortcutManager.setDynamicShortcuts(links);
                                refreshList();
                            }
                        })
                        .show();
            });
        }

        void bind(String id, String shortText, String longText, Transaction transaction) {
            this.id = id;
            this.shortText = shortText;
            this.longText = longText;
            this.transaction = transaction;
            binding.shortText.setText(shortText);
            binding.longText.setText(longText);
            if (transaction.getOtherTransactionId() != null) {
                binding.iconType.setImageResource(R.drawable.ic_arrow_transfer_24dp);
            } else if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                binding.iconType.setImageResource(R.drawable.ic_arrow_income_24dp);
            } else {
                binding.iconType.setImageResource(R.drawable.ic_arrow_expense_24dp);
            }
            binding.iconConfirm.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            Category category = database.getCategoryDao().get(transaction.getCategoryId());
            if (category != null) {
                binding.category.setVisibility(View.VISIBLE);
                binding.category.setText(category.getFullName());
            } else {
                binding.category.setVisibility(View.GONE);
            }
            Receiver receiver = database.getReceiverDao().get(transaction.getReceiverId());
            if (receiver != null) {
                binding.receiver.setVisibility(View.VISIBLE);
                binding.receiver.setText(receiver.getName());
            } else {
                binding.receiver.setVisibility(View.GONE);
            }
            Project project = database.getProjectDao().get(transaction.getProjectId());
            if (project != null) {
                binding.project.setVisibility(View.VISIBLE);
                binding.project.setText(project.getName());
            } else {
                binding.project.setVisibility(View.GONE);
            }
            String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                binding.memo.setVisibility(View.VISIBLE);
                binding.memo.setText(memo);
            } else {
                binding.memo.setVisibility(View.GONE);
            }
            Currency currency = database.getCurrencyDao().getForAccount(transaction.getAccountId());
            if (currency != null) {
                binding.amount.setText(currency.amountToText(transaction.getAmount()));
            }
            Account account = database.getAccountDao().get(transaction.getAccountId());
            if (account != null) {
                binding.accountName.setText(account.getName());
            }
        }

        @Override
        public void onClick(View v) {
            Intent intent = new Intent(getContext(), LinkEditActivity.class);
            LinksHelper.setData(intent, transaction);
            Bundle bundle = intent.getExtras();
            if (bundle != null) {
                LinksHelper.setId(bundle, id);
                LinksHelper.setShortTitle(bundle, shortText);
                LinksHelper.setLongTitle(bundle, longText);
            }
            startActivity(intent);
        }
    }

    private class LinksAdapter extends RecyclerView.Adapter<LinkViewHolder> {
        private List<LinkInfo> items = Collections.emptyList();

        @NonNull
        @Override
        public LinkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new LinkViewHolder(ListItemLinkBinding.inflate(layoutInflater, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull LinkViewHolder holder, int position) {
            LinkInfo linkInfo = items.get(position);
            holder.bind(linkInfo.id, linkInfo.shortText, linkInfo.longText, linkInfo.transaction);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        void setItems(List<LinkInfo> list) {
            this.items = list;
            notifyDataSetChanged();
        }
    }
}
