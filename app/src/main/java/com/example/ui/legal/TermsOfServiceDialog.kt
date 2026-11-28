package com.example.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

@Composable
fun TermsOfServiceDialog(
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .testTag("dialog_terms_of_service")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.termsOfServiceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) "नियम एवं शर्तें • प्रभावी: 2026" else "Terms & Conditions • Effective: 2026",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Medical Warning Banner
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = if (isHindi) "महत्वपूर्ण स्वास्थ्य एवं पोषण अस्वीकरण" else "Important Medical & Health Disclaimer",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isHindi)
                                        "न्यूट्रीबाइट्स केवल शैक्षिक, आहार योजना और कल्याण संदर्भ उद्देश्यों के लिए है। यह चिकित्सा निदान, उपचार या पंजीकृत चिकित्सक/आहार विशेषज्ञ के परामर्श का विकल्प नहीं है।"
                                    else
                                        "NutriBites is strictly an educational wellness and culinary reference tool grounded in ICMR-NIN nutritional standards. It does NOT provide medical advice, diagnosis, or clinical treatment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Section 1
                    TermsSection(
                        number = "1",
                        title = if (isHindi) "शर्तों की स्वीकृति" else "1. Acceptance of Terms",
                        content = if (isHindi)
                            "न्यूट्रीबाइट्स ऐप का उपयोग करके, आप इन नियमों और शर्तों से बंधे होने के लिए सहमत होते हैं। यदि आप इन शर्तों से असहमत हैं, तो कृपया ऐप का उपयोग बंद कर दें।"
                        else
                            "By accessing or using NutriBites, you agree to be legally bound by these Terms of Service. If you do not agree with any provision, please discontinue using the service."
                    )

                    // Section 2
                    TermsSection(
                        number = "2",
                        title = if (isHindi) "उपयोगकर्ता की जिम्मेदारियां और एलर्जी" else "2. User Obligations & Allergy Disclosure",
                        content = if (isHindi)
                            "• आपको अपने आहार प्रतिबंधों और खाद्य एलर्जी की सटीक जानकारी दर्ज करनी होगी।\n" +
                            "• हालांकि हमारी प्रणाली घोषित एलर्जी को बाहर करने के लिए चिकित्सकीय नियमों को लागू करती है, लेकिन किसी भी भोजन का सेवन करने से पहले सामग्री की व्यक्तिगत जांच करना हमेशा आपकी जिम्मेदारी है।"
                        else
                            "• You agree to provide accurate and up-to-date dietary pattern and allergy information.\n" +
                            "• Although our deterministic engine strictly checks recipes against your declared allergens, you remain solely responsible for verifying physical ingredient packaging and allergen labels prior to consumption."
                    )

                    // Section 3
                    TermsSection(
                        number = "3",
                        title = if (isHindi) "खाता सुरक्षा" else "3. Account Security",
                        content = if (isHindi)
                            "आप अपने क्रेडेंशियल्स की गोपनीयता बनाए रखने और अपने खाते के तहत होने वाली सभी गतिविधियों के लिए पूरी तरह जिम्मेदार हैं।"
                        else
                            "You are responsible for maintaining the confidentiality of your credentials and for all activities that occur under your registered account."
                    )

                    // Section 4
                    TermsSection(
                        number = "4",
                        title = if (isHindi) "बौद्धिक संपदा एवं सामग्री" else "4. Intellectual Property & Reference Data",
                        content = if (isHindi)
                            "ऐप में शामिल भारतीय खाद्य संरचना डेटा (IFCT), आईसीएमआर पोषण संदर्भ, रेसिपी लाइब्रेरी और एआई एल्गोरिदम न्यूट्रीबाइट्स और उसके लाइसेंसदाताओं की बौद्धिक संपदा हैं।"
                        else
                            "All Indian Food Composition reference matrices, ICMR-NIN nutrition algorithms, application software, and trademarks remain the exclusive intellectual property of NutriBites and its licensors."
                    )

                    // Section 5
                    TermsSection(
                        number = "5",
                        title = if (isHindi) "उपयोगकर्ता प्रतिक्रिया और सुझाव" else "5. User Feedbacks & Submissions",
                        content = if (isHindi)
                            "जब आप फीडबैक, रेसिपी विचार या समीक्षाएं सबमिट करते हैं, तो आप न्यूट्रीबाइट्स को ऐप की गुणवत्ता, सटीकता और सुविधाओं में सुधार के लिए उन सुझावों का उपयोग करने का एक गैर-अनन्य, रॉयल्टी-मुक्त अधिकार देते हैं।"
                        else
                            "By submitting suggestions, feature ideas, or reviews through the Feedback section, you grant NutriBites a perpetual, royalty-free license to use your input to improve app features, nutritional accuracy, and culinary recipes."
                    )

                    // Section 6
                    TermsSection(
                        number = "6",
                        title = if (isHindi) "दायित्व की सीमा और क्षेत्राधिकार" else "6. Limitation of Liability & Jurisdiction",
                        content = if (isHindi)
                            "न्यूट्रीबाइट्स को 'जैसा है' (As-is) आधार पर प्रदान किया जाता है। कानून द्वारा अनुमत अधिकतम सीमा तक, हम किसी भी अप्रत्यक्ष, आकस्मिक या परिणामी नुकसान के लिए उत्तरदायी नहीं होंगे। किसी भी विवाद का क्षेत्राधिकार नई दिल्ली, भारत की अदालतों के अधीन होगा।"
                        else
                            "To the fullest extent permitted by applicable law, NutriBites disclaims liability for any indirect, incidental, or consequential damages arising from app usage. These terms shall be governed by the laws of India, under the exclusive jurisdiction of the courts in New Delhi."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Close Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_close_terms_dialog"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.close, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TermsSection(
    number: String,
    title: String,
    content: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}
