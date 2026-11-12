package com.tamixa.platform

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

actual fun isReducedMotionRequested(): Boolean = UIAccessibilityIsReduceMotionEnabled()
