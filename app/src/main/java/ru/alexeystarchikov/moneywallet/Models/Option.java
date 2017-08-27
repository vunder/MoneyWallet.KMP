package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 27.08.2017.
 */

public class Option {
    private int mId;
    private String mName;
    private String mValue;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public String getName() {
        return mName;
    }

    public void setName(String name) {
        mName = name;
    }

    public String getValue() {
        return mValue;
    }

    public void setValue(String value) {
        mValue = value;
    }
}
