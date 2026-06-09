package com.gatowostudio.tenbin.data

/**
 * 誰が払ったか（spec §4）。
 * - [SELF]：自分が払った（＝奢った／立て替えた）
 * - [OTHER]：相手が払った（＝奢られた）
 */
enum class Payer { SELF, OTHER }
