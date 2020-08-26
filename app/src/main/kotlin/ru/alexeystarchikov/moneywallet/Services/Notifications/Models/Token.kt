package ru.alexeystarchikov.moneywallet.Services.Models;

import com.google.gson.annotations.SerializedName;

public class Token {
    @SerializedName("token_type")
    public String tokenType;

    @SerializedName("expires_in")
    public int expiresIn;

    @SerializedName("scope")
    public String scope;

    @SerializedName("access_token")
    public String accessToken;

    @SerializedName("refresh_token")
    public String refreshToken;

    @SerializedName("user_id")
    public String userId;
}
