package ru.alexeystarchikov.moneywallet;

import android.content.Context;

public class SquaredImageView extends androidx.appcompat.widget.AppCompatImageView {
    public SquaredImageView(Context context) {
        super(context);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        setMeasuredDimension(getMeasuredWidth(), getMeasuredWidth());
    }
}
