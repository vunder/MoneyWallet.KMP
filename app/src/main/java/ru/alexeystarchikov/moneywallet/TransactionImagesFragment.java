package ru.alexeystarchikov.moneywallet;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;

public class TransactionImagesFragment extends Fragment {
    private static final int PERMISSIONS_REQUEST = 1;
    private static final int IMAGE_REQUEST = 2;
    private static final int IMAGE_MAX_SIZE = 1024 * 1024;//1Mb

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
    private CompositeDisposable compositeDisposable = new CompositeDisposable();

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
    public void onDestroy() {
        compositeDisposable.dispose();
        super.onDestroy();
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
                selectImage();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void selectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (!hasCamera || !hasStorage) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSIONS_REQUEST);
        } else {
            doSelectImage();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == PERMISSIONS_REQUEST) {
            boolean granted = false;
            for (int res : grantResults) {
                granted = granted || res == PackageManager.PERMISSION_GRANTED;
            }
            if (grantResults.length > 0 && granted) {
                doSelectImage();
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            Bundle extras = data.getExtras();
            if (extras != null && extras.containsKey("data")) {
                Bitmap selectedImage = (Bitmap) data.getExtras().get("data");
                if (selectedImage != null) {
                    addBitmap(selectedImage);
                }
            } else if (getContext() != null) {
                Uri uri = data.getData();
                if (uri != null) {
                    String[] filePathColumn = {MediaStore.Images.Media.DATA};
                    Cursor cursor = getContext().getContentResolver().query(uri,
                            filePathColumn, null, null, null);
                    if (cursor != null) {
                        cursor.moveToFirst();

                        int columnIndex = cursor.getColumnIndex(filePathColumn[0]);
                        String picturePath = cursor.getString(columnIndex);
                        Bitmap bitmap = BitmapFactory.decodeFile(picturePath);
                        if (bitmap != null) {
                            addBitmap(bitmap);
                            bitmap.recycle();
                        }
                        cursor.close();
                    }
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void doSelectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        List<Intent> intentList = new ArrayList<>();

        Intent pickIntent = new Intent(Intent.ACTION_PICK,
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        Intent takePhotoIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        if (hasStorage && hasCamera) {
            addIntentsToList(activity, intentList, pickIntent);
            addIntentsToList(activity, intentList, takePhotoIntent);

            Intent chooserIntent = Intent.createChooser(
                    intentList.remove(intentList.size() - 1),
                    getString(R.string.account_edit_pick_image));

            chooserIntent.putExtra(
                    Intent.EXTRA_INITIAL_INTENTS,
                    intentList.toArray(new Parcelable[]{}));

            getActivity().startActivityForResult(chooserIntent, IMAGE_REQUEST);
        } else if (hasStorage) {
            getActivity().startActivityForResult(pickIntent, IMAGE_REQUEST);
        } else {
            getActivity().startActivityForResult(takePhotoIntent, IMAGE_REQUEST);
        }
    }

    private void addIntentsToList(Context context, List<Intent> list, Intent intent) {
        List<ResolveInfo> resInfo = context.getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo resolveInfo : resInfo) {
            String packageName = resolveInfo.activityInfo.packageName;
            Intent targetedIntent = new Intent(intent);
            targetedIntent.setPackage(packageName);
            list.add(targetedIntent);
        }
    }

    private void addBitmap(Bitmap bitmap) {
        byte[] bytes = bitmapToPNGByteArray(bitmap);

        if (bytes != null) {
            if (bytes.length > IMAGE_MAX_SIZE) {
                //Need to reduce size
                compositeDisposable.add(reduceImageSize(bitmap, bytes.length).subscribe(mViewModel::addImage));
            } else {
                mViewModel.addImage(bytes);
            }
        }
    }

    private byte[] bitmapToPNGByteArray(Bitmap bitmap) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        byte[] bytes = stream.toByteArray();
        try {
            stream.close();
        } catch (IOException e) {
            bytes = null;
            e.printStackTrace();
        }
        return bytes;
    }

    private Maybe<byte[]> reduceImageSize(Bitmap bitmap, int currentSize) {
        return Maybe.create(source -> {
            //First - big resize to make size closer to IMAGE_MAX_SIZE limit
            Bitmap resized = genericResize(bitmap, currentSize);
            byte[] bytes = bitmapToPNGByteArray(resized);
            while (bytes.length > IMAGE_MAX_SIZE) {
                //Reducing by 5% until we'd fix image size limit
                Bitmap reduced = reduceSize(resized, 0.95f);
                resized.recycle();
                resized = reduced;
                bytes = bitmapToPNGByteArray(resized);
            }
            resized.recycle();
            source.onSuccess(bytes);
        });
    }

    /**
     * Generic resize. Scaling factor is array size divided by 2 because scale applies to width and height separate
     * @param bitmap Source bitmap
     * @param currentSize Source encoded array size
     * @return Resized bitmap
     */
    private Bitmap genericResize(Bitmap bitmap, int currentSize) {
        float scale = ((float) IMAGE_MAX_SIZE) / currentSize / 2;
        return reduceSize(bitmap, scale);
    }

    /**
     * Scaled resize
     * @param bitmap Source bitmap
     * @param scale Desired scale: <1 - reduce size, >1 - enlarge size
     * @return Resized bitmap
     */
    private Bitmap reduceSize(Bitmap bitmap, float scale) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        // CREATE A MATRIX FOR THE MANIPULATION
        Matrix matrix = new Matrix();
        // RESIZE THE BIT MAP
        matrix.postScale(scale, scale);

        // "RECREATE" THE NEW BITMAP
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, false);
    }

    private static class ImageViewHolder extends RecyclerView.ViewHolder {
        private SquaredImageView siv;

        ImageViewHolder(@NonNull LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction_image, parent, false));

            siv = itemView.findViewById(R.id.image);
        }

        void bind(@NonNull TransactionImage image) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(image.getImage(), 0, image.getImage().length);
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
