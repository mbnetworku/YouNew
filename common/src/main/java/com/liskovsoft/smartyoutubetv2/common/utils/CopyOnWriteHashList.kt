package com.liskovsoft.smartyoutubetv2.common.utils

import java.util.concurrent.CopyOnWriteArrayList

open class CopyOnWriteHashList<T> : CopyOnWriteArrayList<T>() {
    override fun add(element: T): Boolean {
        val index = size - 1
        if (element == null || (index >= 0 && indexOf(element) == index)) {
            return false
        } else if (contains(element)) {
            remove(element)
        }

        return super.add(element)
    }

    override fun add(index: Int, element: T) {
        if (element == null || (index >= 0 && indexOf(element) == index)) {
            return
        } else if (contains(element)) {
            remove(element)
        }

        if (index in 0 until size) {
            super.add(index, element)
        } else {
            super.add(element)
        }
    }
}
