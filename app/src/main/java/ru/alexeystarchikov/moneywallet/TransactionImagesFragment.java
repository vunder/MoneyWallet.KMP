package ru.alexeystarchikov.moneywallet;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;

public class TransactionImagesFragment extends TransactionFragmentBase {
    public static TransactionImagesFragment newInstance() {
        return new TransactionImagesFragment();
    }

    private Unbinder mUnbinder;
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;
    private ImagesAdapter adapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.images().observe(getViewLifecycleOwner(), adapter::setItems);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_images, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        if (getContext() != null) {
            int orientation = getResources().getConfiguration().orientation;
            recyclerView.setLayoutManager(new GridLayoutManager(getContext(), orientation == Configuration.ORIENTATION_PORTRAIT ? 2 : 4));
            adapter = new ImagesAdapter();
            recyclerView.setAdapter(adapter);
        }

        return view;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction_images, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_image_add) {
//            ImageEditDialogFragment fragment = ImageEditDialogFragment.newInstance(null, null,
//                    mViewModel.getNewSplitAmount(), null, mViewModel.getCurrency().getId());
//            fragment.setDialogListener(split -> mViewModel.addSplit(split));
//            fragment.show(getChildFragmentManager(), "AddImage");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private static class ImageViewHolder extends RecyclerView.ViewHolder {

        ImageViewHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction_image, parent));
        }
    }

    private class ImagesAdapter extends RecyclerView.Adapter<ImageViewHolder> {

        private List<TransactionImage> images = new ArrayList<>();

        @NonNull
        @Override
        public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ImageViewHolder(layoutInflater, parent);
        }

        @Override
        public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {

        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        void setItems(List<TransactionImage> images) {
            this.images.clear();
            this.images.addAll(images);
            notifyDataSetChanged();
        }
    }
}
