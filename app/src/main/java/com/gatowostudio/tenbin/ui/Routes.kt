package com.gatowostudio.tenbin.ui

/** ナビゲーションのルートと引数キー。 */
object Routes {
    const val ARG_PERSON_ID = "personId"
    const val ARG_TRANSACTION_ID = "transactionId"

    /** 新規（未保存）を表すセンチネル ID。 */
    const val NEW_ID = -1L

    const val HOME = "home"
    const val ARCHIVED = "archived"

    const val DETAIL = "detail/{$ARG_PERSON_ID}"

    fun detail(personId: Long) = "detail/$personId"

    const val PERSON_EDIT = "person?$ARG_PERSON_ID={$ARG_PERSON_ID}"

    fun personEdit(personId: Long = NEW_ID) = "person?$ARG_PERSON_ID=$personId"

    const val TRANSACTION_EDIT = "tx/{$ARG_PERSON_ID}?$ARG_TRANSACTION_ID={$ARG_TRANSACTION_ID}"

    fun transactionEdit(
        personId: Long,
        transactionId: Long = NEW_ID,
    ) =
        "tx/$personId?$ARG_TRANSACTION_ID=$transactionId"
}
