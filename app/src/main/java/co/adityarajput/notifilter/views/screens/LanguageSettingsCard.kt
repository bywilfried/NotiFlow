package co.adityarajput.notifilter.views.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import co.adityarajput.notifilter.R
import co.adityarajput.notifilter.utils.LANGUAGE_ENGLISH
import co.adityarajput.notifilter.utils.LANGUAGE_FRENCH
import co.adityarajput.notifilter.utils.LANGUAGE_SPANISH
import co.adityarajput.notifilter.utils.LANGUAGE_GERMAN
import co.adityarajput.notifilter.utils.LANGUAGE_ITALIAN
import co.adityarajput.notifilter.utils.LANGUAGE_PORTUGUESE
import co.adityarajput.notifilter.utils.LANGUAGE_DUTCH
import co.adityarajput.notifilter.utils.LANGUAGE_SYSTEM
import co.adityarajput.notifilter.utils.LANGUAGE_CHINESE_CN
import co.adityarajput.notifilter.utils.LANGUAGE_CHINESE_HK
import co.adityarajput.notifilter.utils.LANGUAGE_CHINESE_TW
import co.adityarajput.notifilter.utils.appLanguage
import co.adityarajput.notifilter.utils.setAppLanguage

@Composable
fun LanguageSettingsCard() {
    val context = LocalContext.current
    var selectedLanguage by remember { mutableStateOf(context.appLanguage()) }
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf(
        LANGUAGE_SYSTEM to R.string.language_system,
        LANGUAGE_ENGLISH to R.string.language_english,
        LANGUAGE_FRENCH to R.string.language_french,
        LANGUAGE_SPANISH to R.string.language_spanish,
        LANGUAGE_GERMAN to R.string.language_german,
        LANGUAGE_ITALIAN to R.string.language_italian,
        LANGUAGE_PORTUGUESE to R.string.language_portuguese,
        LANGUAGE_DUTCH to R.string.language_dutch,
        LANGUAGE_CHINESE_CN to R.string.language_chinese_cn,
        LANGUAGE_CHINESE_HK to R.string.language_chinese_hk,
        LANGUAGE_CHINESE_TW to R.string.language_chinese_tw,
    )
    val selectedLabel = languages.firstOrNull { it.first == selectedLanguage }?.second
        ?: R.string.language_system

    Card(
        Modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.padding_small)),
    ) {
        Text(
            stringResource(R.string.settings_section_language),
            Modifier.padding(
                dimensionResource(R.dimen.padding_large),
                dimensionResource(R.dimen.padding_medium),
            ),
            fontWeight = FontWeight.Medium,
        )
        Text(
            stringResource(R.string.language_description),
            Modifier.padding(horizontal = dimensionResource(R.dimen.padding_large)),
            style = MaterialTheme.typography.bodySmall,
        )
        Box(
            Modifier.padding(
                horizontal = dimensionResource(R.dimen.padding_large),
                vertical = dimensionResource(R.dimen.padding_medium),
            ),
        ) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(selectedLabel),
                    modifier = Modifier.weight(1f),
                )
                Text("▾")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                languages.forEach { (languageTag, label) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label)) },
                        onClick = {
                            expanded = false
                            if (selectedLanguage != languageTag) {
                                selectedLanguage = languageTag
                                context.setAppLanguage(languageTag)
                            }
                        },
                    )
                }
            }
        }
    }
}
