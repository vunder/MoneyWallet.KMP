package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;

public class LinksFragment extends Fragment {
    public static LinksFragment newInstance() {
        LinksFragment fragment = new LinksFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

//        AppCompatActivity activity = (AppCompatActivity) getActivity();
//        if (activity != null)
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_links, container, false);

        unbinder = ButterKnife.bind(this, view);

        List<Integer> list = new ArrayList<>();
        try {
            Field[] fields = android.R.drawable.class.getDeclaredFields();
            for (Field field : fields) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    list.add(field.getInt(null));
                }
            }
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(new Adapter(list));
        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    static class VH extends RecyclerView.ViewHolder {
        private Unbinder unbinder;

        @BindView(R.id.short_text)
        TextView shortText;
        @BindView(R.id.long_text)
        TextView longText;
        @BindView(R.id.icon_type)
        ImageView iconType;
        @BindView(R.id.icon_confirm)
        ImageView iconConfirm;
        @BindView(R.id.category)
        TextView textCategory;
        @BindView(R.id.receiver)
        TextView textReceiver;
        @BindView(R.id.project)
        TextView textProject;
        @BindView(R.id.memo)
        TextView textMemo;
        @BindView(R.id.amount)
        TextView textAmount;
        @BindView(R.id.account_name_or_balance)
        TextView textAccountOrBalance;

        private VH(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_link, parent, false));

            unbinder = ButterKnife.bind(itemView);
        }

        void bind() {
//            iconType.setImageResource(res);
        }

        void recycle() {
            unbinder.unbind();
        }
    }

    private class Adapter extends RecyclerView.Adapter<VH> {
        private List<Integer> items;

        Adapter(List<Integer> list) {
            this.items = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new VH(layoutInflater, parent);
        }

        @Override
        public void onViewRecycled(@NonNull VH holder) {
            holder.recycle();
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            holder.bind();
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
