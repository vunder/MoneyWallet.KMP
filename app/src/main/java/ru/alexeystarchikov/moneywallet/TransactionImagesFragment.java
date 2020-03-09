package ru.alexeystarchikov.moneywallet;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;

public class TransactionImagesFragment extends Fragment {
    public static TransactionImagesFragment newInstance() {
        return new TransactionImagesFragment();
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private TransactionEditViewModel mViewModel;
    private Unbinder mUnbinder;
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;
    private ImagesAdapter adapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }

            activity.setTitle(R.string.images_text);

            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (mViewModelFactory != null) {
                mViewModel = new ViewModelProvider(activity, mViewModelFactory).get(TransactionEditViewModel.class);
            } else {
                mViewModel = new ViewModelProvider(activity).get(TransactionEditViewModel.class);
            }
        }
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
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
            case R.id.menu_image_add:
//            ImageEditDialogFragment fragment = ImageEditDialogFragment.newInstance(null, null,
//                    mViewModel.getNewSplitAmount(), null, mViewModel.getCurrency().getId());
//            fragment.setDialogListener(split -> mViewModel.addSplit(split));
//            fragment.show(getChildFragmentManager(), "AddImage");
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private static class ImageViewHolder extends RecyclerView.ViewHolder {
        private SquaredImageView siv;

        ImageViewHolder(@NonNull LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction_image, parent));

            siv = itemView.findViewById(R.id.image);
        }

        void bind(@NonNull TransactionImage image) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            Bitmap bitmap = BitmapFactory.decodeByteArray(image.getImage(), 0, image.getImage().length, options);
            siv.setImageBitmap(bitmap);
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
            holder.bind(images.get(position));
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
