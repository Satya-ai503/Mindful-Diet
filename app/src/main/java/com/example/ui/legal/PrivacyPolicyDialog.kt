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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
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
fun PrivacyPolicyDialog(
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
                .testTag("dialog_privacy_policy")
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
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.privacyPolicyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) "अंतिम अद्यतन: नवंबर 2026 • भारत एवं वैश्विक नीति" else "Last updated: November 2026 • India & Global",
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
                    // Summary Banner
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isHindi)
                                    "माइंडफुल डाइट आपकी गोपनीयता का सम्मान करता है। आपका स्वास्थ्य डेटा विज्ञापनदाताओं को कभी नहीं बेचा जाता है और सुरक्षित रूप से एन्क्रिप्ट किया जाता है।"
                                else
                                    "Mindful Diet respects your privacy. Your personal nutrition and wellness data is NEVER sold to advertisers or third-party data brokers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Section 1
                    PolicySection(
                        number = "1",
                        title = if (isHindi) "हम कौन सा डेटा एकत्र करते हैं" else "Information We Collect",
                        content = if (isHindi)
                            "• खाता जानकारी: आपका नाम, ईमेल पता और सुरक्षित पासवर्ड हैश।\n" +
                            "• स्वास्थ्य और प्रोफ़ाइल मेट्रिक्स: आयु, ऊंचाई, वजन, शारीरिक गतिविधि स्तर और लक्षित कैलोरी।\n" +
                            "• आहार प्राथमिकताएं और एलर्जी: शाकाहारी/जैन/वीगन प्राथमिकताएं, क्षेत्रीय पसंद, और घोषित खाद्य एलर्जी।\n" +
                            "• दैनिक ट्रैकिंग लॉग: दैनिक भोजन लॉग, पानी का सेवन (ml), और कदमों की संख्या (Steps)।"
                        else
                            "• Account Information: Your full name, email address, and encrypted credentials.\n" +
                            "• Health & Profile Metrics: Age, height, weight, activity level, and ICMR calorie goals.\n" +
                            "• Dietary Patterns & Allergies: Food choices (Vegetarian, Jain, Vegan, etc.), regional culinary preferences, and declared food allergies.\n" +
                            "• Daily Tracking Logs: Logged meals, water consumption in milliliters, and daily step telemetry."
                    )

                    // Section 2
                    PolicySection(
                        number = "2",
                        title = if (isHindi) "डेटा का उपयोग कैसे किया जाता है" else "How We Use Your Data",
                        content = if (isHindi)
                            "• भारतीय पोषण मानकों (ICMR-NIN IFCT 2026) के अनुसार आपके आहार के प्रोटीन, कार्ब्स, फैट और फाइबर की गणना करने के लिए।\n" +
                            "• आपके द्वारा घोषित एलर्जी और रसोई के बर्तनों के अनुसार सुरक्षित व्यंजन सुझाव प्रदान करने के लिए।\n" +
                            "• आपकी दैनिक प्रगति, पानी के सेवन और स्वस्थ आदतों को ट्रैक करने के लिए।"
                        else
                            "• To compute accurate macronutrient splits (protein, carbs, fats, fiber) grounded in the Indian Food Composition Tables (IFCT / ICMR-NIN).\n" +
                            "• To safeguard you by strictly excluding declared allergens and adapting recipes to your confirmed cookware.\n" +
                            "• To monitor your hydration, step activity, and wellness trajectory."
                    )

                    // Section 3
                    PolicySection(
                        number = "3",
                        title = if (isHindi) "एआई और गूगल जेमिनी का उपयोग" else "Artificial Intelligence & Google Gemini",
                        content = if (isHindi)
                            "माइंडफुल डाइट आपकी अनुमति से खाद्य विश्लेषण और रेसिपी सुझावों के लिए Google Gemini मॉडल का उपयोग करता है। आपके द्वारा पूछे गए भोजन प्रश्न केवल तुरंत उत्तर देने के लिए प्रोसेस किए जाते हैं। हम आपका व्यक्तिगत स्वास्थ्य डेटा किसी भी बाहरी विज्ञापनदाता या सार्वजनिक एलएलएम प्रशिक्षण के साथ साझा नहीं करते हैं।"
                        else
                            "Mindful Diet uses Google Gemini models for food-fit analysis and recipe recommendations solely upon your request. AI inference is used in real-time to analyze dish constituents. Your personal health profile is NEVER sold, shared with advertising brokers, or used to train public foundational models."
                    )

                    // Section 4
                    PolicySection(
                        number = "4",
                        title = if (isHindi) "डेटा सुरक्षा और क्लाउड सिंक" else "Security & Cloud Storage",
                        content = if (isHindi)
                            "आपका डेटा Google Cloud Firebase Firestore में सुरक्षित रूप से संग्रहीत होता है, जो प्रति-उपयोगकर्ता शून्य-विश्वास सुरक्षा नियमों (Zero-Trust Security Rules) द्वारा संरक्षित है। केवल आप ही अपने व्यक्तिगत भोजन और गतिविधि लॉग को एक्सेस, अपडेट या डिलीट कर सकते हैं।"
                        else
                            "Your data is safeguarded in Google Cloud Firebase Firestore with per-user zero-trust security rules and TLS 1.3 transit encryption. Only your authenticated user ID can read or modify your personal logs and profile."
                    )

                    // Section 5
                    PolicySection(
                        number = "5",
                        title = if (isHindi) "उपयोगकर्ता के अधिकार और खाता हटाना" else "Your Rights & Account Erasure",
                        content = if (isHindi)
                            "• एक्सेस और सुधार: आप कभी भी अपनी प्रोफ़ाइल और आहार सेटिंग्स को अपडेट कर सकते हैं।\n" +
                            "• पूर्ण डेटा विलोपन (Right to be Forgotten): प्रोफ़ाइल सेटिंग्स में 'खाता हटाएं' बटन पर क्लिक करके आप अपना सारा डेटा तुरंत और स्थायी रूप से मिटा सकते हैं।"
                        else
                            "• Access & Rectification: You may review and edit your profile and dietary preferences at any time.\n" +
                            "• Instant & Permanent Erasure: You have the unconditional right to erase your account, meal history, and health logs permanently via the 'Delete Account' option in Profile Settings."
                    )

                    // Section 6
                    PolicySection(
                        number = "6",
                        title = if (isHindi) "संपर्क एवं शिकायत निवारण" else "Contact & Grievance Officer",
                        content = if (isHindi)
                            "यदि आपके पास इस गोपनीयता नीति या अपने व्यक्तिगत डेटा के संबंध में कोई प्रश्न है, तो आप हमारे शिकायत निवारण अधिकारी से संपर्क कर सकते हैं:\nईमेल: privacy@mindfuldiet.in\nपता: माइंडफुल डाइट प्राइवेट लिमिटेड, नई दिल्ली, भारत।"
                        else
                            "For any privacy queries, grievance redressal, or data protection concerns, contact our designated Grievance Officer at:\nEmail: privacy@mindfuldiet.in\nAddress: Mindful Diet Wellness, New Delhi, India."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Close Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_close_privacy_dialog"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.close, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PolicySection(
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
                color = MaterialTheme.colorScheme.primary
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
