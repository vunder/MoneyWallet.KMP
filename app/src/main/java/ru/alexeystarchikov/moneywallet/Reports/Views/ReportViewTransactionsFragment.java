package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.sqlite.db.SupportSQLiteQuery;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction;
import ru.alexeystarchikov.moneywallet.TransactionActivity;

public class ReportViewTransactionsFragment extends ReportViewFragmentBase {
    private Unbinder unbinder;
    private TransactionAdapter adapter;

    @BindView(R.id.list_transactions)
    RecyclerView transactionsView;
    @BindView(R.id.no_transactions)
    TextView noTransactionsTextView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_transactions, container, false);
        unbinder = ButterKnife.bind(this, view);

        transactionsView.setLayoutManager(new LinearLayoutManager(getContext()));

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.selectedChartItem().observe(getViewLifecycleOwner(), chartItem -> {
            SupportSQLiteQuery query = ((ReportItemTransaction) viewModel).createTransactionsQuery(chartItem);
            if (query != null) {
                transactionsView.setVisibility(View.VISIBLE);
                if (adapter != null) {
                    adapter.mTransactionsList.removeObservers(getViewLifecycleOwner());
                }
                adapter = new TransactionAdapter(
                        getActivity(),
                        database,
                        database.getTransactionDao().getTransactions(query),
                        id -> {
                            Intent transactionIntent = TransactionActivity.newIntent(getContext(), (int) id);
                            startActivity(transactionIntent);
                        },
                        null
                );
                adapter.mTransactionsList.observe(getViewLifecycleOwner(), pagedList ->
                {
                    adapter.submitList(pagedList);
                    noTransactionsTextView.setVisibility(pagedList.isEmpty()
                            ? View.VISIBLE
                            : View.GONE
                    );
                });
                transactionsView.setAdapter(adapter);
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }
}
