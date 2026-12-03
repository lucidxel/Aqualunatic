package com.aqualunatic.player.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne

Ниже — полный комплект файлов для офлайн-плеера **Aqualunatic** на Kotlin + Jetpack Compose с реальным аппаратным размытием и эффектом преломления **Liquid Glass** (библиотека Haze 2) и плеером Media3 (ExoPlayer). Проект настроен для прямой сборки APK в GitHub Actions.

### Структура файлов в репозитории

```text
├── .github/workflows/build.yml
├── gradle.properties
├── settings.gradle.kts
├── build.gradle.kts
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        │   ├── drawable/
        │   │   ├── ic_launcher_background.xml
        │   │   └── ic_launcher_foreground.xml
        │   ├── mipmap-anydpi-v26/
        │   │   └── ic_launcher.xml
        │   └── values/
        │       ├── strings.xml
        │       └── themes.xml
        └── java/com/aqualunatic/player/
            ├── MainActivity.kt
            ├── data/MusicRepository.kt
            ├── model/Track.kt
            ├── service/PlaybackService.kt
            └── ui/
                ├── PlayerViewModel.kt
                ├── components/GlassComponents.kt
                ├── screens/LibraryScreen.kt
                ├── screens/NowPlayingScreen.kt
                └── theme/Theme.kt
