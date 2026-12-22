package com.tothefor.core;

/** 业务错误信息接口，由枚举或常量类实现，为异常与统一返回结果提供错误码和提示消息 */
public interface BizError {

    /**
     * 根据错误码与消息创建一个匿名错误信息对象。
     *
     * @param errorCode    错误码
     * @param errorMessage 错误消息
     * @return 持有指定错误码与消息的错误信息对象
     */
    default BizError of(int errorCode, String errorMessage) {
        return new BizError() {
            /**
             * 返回创建时传入的错误码。
             *
             * @return 错误码
             */
            @Override
            public int errorCode() {
                return errorCode;
            }

            /**
             * 返回创建时传入的错误消息。
             *
             * @return 错误消息
             */
            @Override
            public String errorMessage() {
                return errorMessage;
            }
        };
    }

    /**
     * 获取错误码。
     *
     * @return 错误码
     */
    int errorCode();

    /**
     * 获取错误消息。
     *
     * @return 错误消息
     */
    String errorMessage();
}
