package com.example.appmedia3.extension

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.appmedia3.R

/**
 * Created by Sonpx on 20/03/2025
 * Copyright(©)Cloudxanh. All rights reserved.
 */

/**
 * Replaces the current fragment in the activity's fragment container.
 *
 * @param fragment The new fragment to display.
 * @param addToBackStack Whether to add this transaction to the back stack. Default is `true`.
 */
fun AppCompatActivity.replaceFragment(
    fragment: Fragment,
    addToBackStack: Boolean = true,
) {
    supportFragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.slide_in_right,  // enter animation for incoming fragment
            R.anim.fade_out,        // exit animation for outgoing fragment
            R.anim.fade_in,         // enter animation when popped from backstack
            R.anim.slide_out_right  // exit animation when popped from backstack
        )
        replace(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        if (addToBackStack) {
            addToBackStack(fragment::class.java.simpleName)
        }
        commit()
    }
}

/**
 * Adds a new fragment on top of the current one, using slide animations.
 *
 * @param fragment The fragment to be added.
 * @param addToBackStack Whether to add this transaction to the back stack. Default is `true`.
 */
fun AppCompatActivity.addFragment(
    fragment: Fragment,
    addToBackStack: Boolean = true,
) {
    supportFragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.slide_in_right,  // enter animation for incoming fragment
            R.anim.fade_out,        // exit animation for outgoing fragment
            R.anim.fade_in,         // enter animation when popped from backstack
            R.anim.slide_out_right  // exit animation when popped from backstack
        )
        add(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        if (addToBackStack) {
            addToBackStack(fragment::class.java.simpleName)
        }
        commit()
    }
}

/**
 * Replaces the current fragment with a new one, using slide animations.
 *
 * @param fragment The new fragment to be displayed.
 * @param addToBackStack Whether to add this transaction to the back stack. Default is `true`.
 */
fun Fragment.replaceFragment(
    fragment: Fragment,
    addToBackStack: Boolean = true,
) {
    requireActivity().supportFragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.custom_slide_in_right,
            R.anim.custom_slide_out_left,
            R.anim.custom_slide_in_left,
            R.anim.custom_slide_out_right
        )

        /*setCustomAnimations(
            android.R.anim.slide_in_left,
            android.R.anim.slide_out_right,
            android.R.anim.slide_in_left,
            android.R.anim.slide_out_right
        )*/

        /*setCustomAnimations(
            R.anim.enter_from_right,
            R.anim.exit_to_left,
            R.anim.enter_from_left,
            R.anim.exit_to_right
        )*/
        setReorderingAllowed(true) // Quan trọng để tránh hiệu ứng chồng lấp
        replace(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        if (addToBackStack) {
            addToBackStack(fragment::class.java.simpleName)
        }
        commit()
    }
}

/**
 * Adds a new fragment on top of the current one, using slide animations.
 *
 * @param fragment The fragment to be added.
 * @param addToBackStack Whether to add this transaction to the back stack. Default is `true`.
 */
fun Fragment.addFragment(
    fragment: Fragment,
    addToBackStack: Boolean = true,
) {
    requireActivity().supportFragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.slide_in_right,  // enter animation for incoming fragment
            R.anim.fade_out,        // exit animation for outgoing fragment
            R.anim.fade_in,         // enter animation when popped from backstack
            R.anim.slide_out_right  // exit animation when popped from backstack
        )
        add(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        if (addToBackStack) {
            addToBackStack(fragment::class.java.simpleName)
        }
        commit()
    }
}

/**
 * Navigates up by popping the back stack or finishing the activity if no fragments remain.
 *
 * If there are fragments in the back stack, it removes the top one. Otherwise, it finishes the activity.
 */
fun Fragment.navigateUp() {
    val fragmentManager = requireActivity().supportFragmentManager
    if (fragmentManager.backStackEntryCount > 0) {
        fragmentManager.popBackStack()
    } else {
        requireActivity().finish()
    }
}

/**
 * Pops fragments from the back stack up to the specified target fragment.
 *
 * If the target fragment exists in the back stack, all fragments above it will be removed.
 * If `inclusive` is set to `true`, the target fragment itself will also be removed.
 *
 * @param targetFragment The fragment class to pop up to.
 * @param inclusive Whether to remove the target fragment as well. Default is `false`.
 */
fun Fragment.popUpTo(targetFragment: Class<out Fragment>, inclusive: Boolean = false) {
    requireActivity().supportFragmentManager.popBackStack(
        targetFragment.simpleName,
        if (inclusive) FragmentManager.POP_BACK_STACK_INCLUSIVE else 0
    )
}

/**
 * Launches a fragment as a single instance (avoids duplicate instances in the back stack).
 *
 * If a fragment of the same class already exists in the fragment manager, this function does nothing.
 * Otherwise, it replaces the current fragment and adds it to the back stack.
 *
 * @param fragment The fragment to launch.
 */
fun Fragment.launchSingleTop(
    fragment: Fragment,
    addToBackStack: Boolean = false,
) {
    val fragmentManager = requireActivity().supportFragmentManager
    val existingFragment = fragmentManager.findFragmentByTag(fragment::class.java.simpleName)

    if (existingFragment == null) {
        fragmentManager.beginTransaction().apply {
            setCustomAnimations(
                R.anim.slide_in_right,  // enter animation for incoming fragment
                R.anim.fade_out,        // exit animation for outgoing fragment
                R.anim.fade_in,         // enter animation when popped from backstack
                R.anim.slide_out_right  // exit animation when popped from backstack
            )
            replace(R.id.fragment_container, fragment, fragment::class.java.simpleName)
            if (addToBackStack) {
                addToBackStack(fragment::class.java.simpleName)
            }
            commit()
        }
    }
}

/**
 * Clears the entire back stack and navigates to a new fragment.
 *
 * @param fragment The destination fragment.
 */
fun Fragment.replaceWithNewRoot(
    fragment: Fragment,
) {
    val fragmentManager = requireActivity().supportFragmentManager
    fragmentManager.popBackStack(
        null,
        FragmentManager.POP_BACK_STACK_INCLUSIVE
    ) // Xóa toàn bộ BackStack
    fragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.slide_in_right,  // enter animation for incoming fragment
            R.anim.fade_out,        // exit animation for outgoing fragment
            R.anim.fade_in,         // enter animation when popped from backstack
            R.anim.slide_out_right  // exit animation when popped from backstack
        )
        replace(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        commit()
    }
}

fun AppCompatActivity.replaceWithNewRoot(
    fragment: Fragment,
) {
    val fragmentManager = supportFragmentManager
    fragmentManager.popBackStack(
        null,
        FragmentManager.POP_BACK_STACK_INCLUSIVE
    ) // Xóa toàn bộ BackStack
    fragmentManager.beginTransaction().apply {
        setCustomAnimations(
            R.anim.slide_in_right,  // enter animation for incoming fragment
            R.anim.fade_out,        // exit animation for outgoing fragment
            R.anim.fade_in,         // enter animation when popped from backstack
            R.anim.slide_out_right  // exit animation when popped from backstack
        )
        replace(R.id.fragment_container, fragment, fragment::class.java.simpleName)
        commit()
    }
}

/**
 * Pops back to the first found fragment in the provided list if it exists in the back stack.
 * If none of the fragments are found, it triggers the [onNotFound] callback.
 *
 * @param fragmentClasses List of fragment classes to search for in the back stack.
 * @param onNotFound Callback executed if none of the fragments are found.
 * @return `true` if a fragment was found and popped, `false` otherwise.
 */
fun Fragment.popBackToAnyFragment(
    vararg fragmentClasses: Class<out Fragment>,
    onNotFound: (() -> Unit)? = null
): Boolean {
    val fragmentManager = requireActivity().supportFragmentManager

    for (fragmentClass in fragmentClasses) {
        val tag = fragmentClass.simpleName
        if (fragmentManager.findFragmentByTag(tag) != null) {
            fragmentManager.popBackStack(tag, 0)
            return true
        }
    }

    // Không tìm thấy Fragment nào trong BackStack → Gọi callback xử lý
    onNotFound?.invoke()
    return false
}


/**
 * Clears the entire fragment back stack, leaving only the root fragment.
 *
 * This function pops all fragments until the first fragment in the back stack is reached, effectively resetting the navigation stack.
 */
fun Fragment.clearBackStack() {
    val fragmentManager = requireActivity().supportFragmentManager
    if (fragmentManager.backStackEntryCount > 0) {
        val firstEntry = fragmentManager.getBackStackEntryAt(0)
        fragmentManager.popBackStack(firstEntry.id, FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }
}


// - replaceFragment(fragment, addToBackStack): Thay thế fragment hiện tại, hỗ trợ back stack.
// - addFragment(fragment, addToBackStack): Thêm một fragment mà không thay thế fragment hiện tại.
// - navigateUp(): Quay lại màn trước hoặc đóng app nếu không còn fragment nào.
// - popUpTo(targetFragment, inclusive): Xóa tất cả fragment đến fragment chỉ định.
// - launchSingleTop(fragment): Không tạo nhiều instance của cùng một fragment.
// - clearBackStack(): Xóa toàn bộ fragment, quay về fragment gốc.

// setCustomAnimations(
//        R.anim.slide_in_right,  // enter animation for incoming fragment
//        R.anim.fade_out,        // exit animation for outgoing fragment
//        R.anim.fade_in,         // enter animation when popped from backstack
//        R.anim.slide_out_right  // exit animation when popped from backstack
//    )

//@AnimRes enterAnim: Int = R.anim.slide_in_right,
//@AnimRes exitAnim: Int = R.anim.slide_out_left,
//@AnimRes popEnterAnim: Int = R.anim.slide_in_left,
//@AnimRes popExitAnim: Int = R.anim.slide_out_right

//popBackToAnyFragment(FragmentC::class.java, FragmentD::class.java, FragmentE::class.java) {
//    Toast.makeText(context, "Không tìm thấy fragment nào trong stack!", Toast.LENGTH_SHORT).show()
//}

//✅ Nếu có FragmentC trong stack → pop về FragmentC.
//✅ Nếu không có FragmentC nhưng có FragmentD → pop về FragmentD.
//✅ Nếu không có FragmentD nhưng có FragmentE → pop về FragmentE.
//✅ Nếu không có Fragment nào, nó giữ nguyên trạng thái và hiển thị thông báo.