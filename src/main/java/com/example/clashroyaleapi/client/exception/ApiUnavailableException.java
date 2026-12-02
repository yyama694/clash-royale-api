package com.example.clashroyaleapi.client.exception;

/** 公式API側の障害・メンテナンス(5xx)、またはタイムアウトや名前解決失敗などの通信エラー。 */
public sealed class ApiUnavailableException extends ClashRoyaleApiException permits ApiMaintenanceException {

    public ApiUnavailableException(String detail, Throwable cause) {
        super("error.unavailable", detail, cause);
    }

    protected ApiUnavailableException(String messageKey, String detail, Throwable cause) {
        super(messageKey, detail, cause);
    }
}
