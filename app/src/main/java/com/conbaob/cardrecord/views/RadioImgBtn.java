package com.conbaob.cardrecord.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.RadioButton;

import androidx.annotation.Nullable;

import com.conbaob.cardrecord.R;


@SuppressLint("AppCompatCustomView")
public class RadioImgBtn extends RadioButton {
    public final static int POSITION_LEFT = 0;
    public final static int POSITION_TOP = 1;
    public final static int POSITION_RIGHT = 2;
    public final static int POSITION_BOTTOM = 3;

    int leftDrawableWidth = 10;
    int leftDrawableHeight = 10;
    int topDrawableWidth = 10;
    int topDrawableHeight = 10;
    int rightDrawableWidth = 10;
    int rightDrawableHeight = 10;
    int bottomDrawableWidth = 10;
    int bottomDrawableHeight = 10;
    Paint mPaint;
    Paint mPaint2;
    Rect mBound;
    Drawable left;
    Drawable top;
    Drawable right;

    Drawable bottom;

    public RadioImgBtn(Context context) {
        super(context);
    }

    public RadioImgBtn(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs, 0);
    }

    public RadioImgBtn(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        getAttributes(context, attrs, defStyleAttr);
    }

    public RadioImgBtn(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        getAttributes(context, attrs, defStyleAttr);
    }

    public void getAttributes(Context context, AttributeSet attrs, int defStyleAttr) {
        /**
         * 获得我们所定义的自定义样式属性
         */
        TypedArray a = context.getTheme().obtainStyledAttributes(attrs, R.styleable.RadioImgBtn, defStyleAttr, 0);
        int n = a.getIndexCount();
        for (int i = 0; i < n; i++) {
            int attr = a.getIndex(i);
            if (attr == R.styleable.RadioImgBtn_drawableWidth_left) {
                leftDrawableWidth = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableHeight_left) {
                leftDrawableHeight = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableWidth_top) {
                topDrawableWidth = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableHeight_top) {
                topDrawableHeight = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableWidth_right) {
                rightDrawableWidth = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableHeight_right) {
                rightDrawableHeight = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableWidth_bottom) {
                bottomDrawableWidth = a.getDimensionPixelSize(attr, 10);
            } else if (attr == R.styleable.RadioImgBtn_drawableHeight_bottom) {
                bottomDrawableHeight = a.getDimensionPixelSize(attr, 10);
            }
        }

        a.recycle();

        /*
         * setCompoundDrawablesWithIntrinsicBounds方法会首先在父类的构造方法中执行，
         * 彼时执行时drawable的大小还都没有开始获取，都是0,
         * 这里获取完自定义的宽高属性后再次调用这个方法，插入drawable的大小
         * */
        setCompoundDrawablesWithIntrinsicBounds(
                left, top, right, bottom);


    }

    /**
     * Sets the Drawables (if any) to appear to the left of, above, to the
     * right of, and below the text. Use {@code null} if you do not want a
     * Drawable there. The Drawables' bounds will be set to their intrinsic
     * bounds.
     * <p>
     * Calling this method will overwrite any Drawables previously set using
     * {@link #setCompoundDrawablesRelative} or related methods.
     * 这里重写这个方法，来设置上下左右的drawable的大小
     *
     * @attr ref android.R.styleable#TextView_drawableLeft
     * @attr ref android.R.styleable#TextView_drawableTop
     * @attr ref android.R.styleable#TextView_drawableRight
     * @attr ref android.R.styleable#TextView_drawableBottom
     */
    @Override
    public void setCompoundDrawablesWithIntrinsicBounds(@Nullable Drawable left,
                                                        @Nullable Drawable top, @Nullable Drawable right, @Nullable Drawable bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;



        if (left != null) {
            left.setBounds(0, 0, leftDrawableWidth, leftDrawableHeight);
        }
        if (right != null) {
            right.setBounds(0, 0, rightDrawableWidth, rightDrawableHeight);
        }
        if (top != null) {
            top.setBounds(0, 0, topDrawableWidth, topDrawableHeight);
        }
        if (bottom != null) {
            bottom.setBounds(0, 0, bottomDrawableWidth, bottomDrawableHeight);
        }

        setCompoundDrawables(left, top, right, bottom);
    }

    /*
     * 代码中动态设置drawable的宽高度
     * */
    public void setDrawableSize(int width, int height, int position) {
        if (position == this.POSITION_LEFT) {
            leftDrawableWidth = width;
            leftDrawableHeight = height;
        }
        if (position == this.POSITION_TOP) {
            topDrawableWidth = width;
            topDrawableHeight = height;
        }
        if (position == this.POSITION_RIGHT) {
            rightDrawableWidth = width;
            rightDrawableHeight = height;
        }
        if (position == this.POSITION_BOTTOM) {
            bottomDrawableWidth = width;
            bottomDrawableHeight = height;
        }
        setCompoundDrawablesWithIntrinsicBounds(
                left, top, right, bottom);
    }
}
