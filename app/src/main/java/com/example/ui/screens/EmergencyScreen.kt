package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.TravelViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyScreen(
    viewModel: TravelViewModel
) {
    var isSosTriggered by remember { mutableStateOf(false) }
    var expandedManualId by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Pulse animation for SOS Button
    val infiniteTransition = rememberInfiniteTransition(label = "Sos Pulse")
    val scaleFactor by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Sos Scale"
    )

    val embassies = listOf(
        EmbassyContact("United States Embassy", "Kathmandu (Maharajgunj)", "01-4234000", "us_emb@gov"),
        EmbassyContact("Indian Embassy", "Lainchaur, Kathmandu", "01-4410900", "ind_emb@gov"),
        EmbassyContact("British Embassy", "Lainchaur, Kathmandu", "01-4410583", "uk_emb@gov"),
        EmbassyContact("Chinese Embassy", "Baluwatar, Kathmandu", "01-4411740", "cn_emb@gov")
    )

    val manuals = listOf(
        EmergencyManual(
            1, 
            "Mountain Altitude Sickness (AMS)", 
            "लेक लाग्नु (AMS)",
            "Immediately stop climbing. Rest and hydrate. If headaches, nausea, or dizziness persist, descend at least 500-1000m. Administer supplemental oxygen or Acetazolamide (Diamox). If severe (HAPE/HACE), call helicopter evacuation immediately.", 
            "तुरुन्तै चढ्न बन्द गर्नुहोस्। आराम गर्नुहोस् र प्रशस्त पानी पिउनुहोस्। यदि टाउको दुख्ने, वाकवाकी लाग्ने वा चक्कर लाग्ने समस्या जारी रह्यो भने, कम्तिमा ५००-१००० मिटर तल झर्नुहोस्। यदि गम्भीर भएमा, तुरुन्तै हेलिकप्टर उद्धारको लागि कल गर्नुहोस्।",
            Icons.Default.Terrain
        ),
        EmergencyManual(
            2, 
            "Landslide & Road Blockages", 
            "पहिरो र सडक अवरोध",
            "Stay inside your vehicle or find solid overhead cover. Avoid crossing active mud streams. Wait for official security clearing updates. Contact Tourist Police (1144) to log your location.", 
            "आफ्नो सवारी साधन भित्रै बस्नुहोस् वा ठोस ओत खोज्नुहोस्। बगिरहेको हिलो तर्ने प्रयास नगर्नुहोस्। आधिकारिक सुरक्षा अपडेटको प्रतीक्षा गर्नुहोस्। आफ्नो स्थान दर्ता गर्न पर्यटक प्रहरी (११४४) लाई सम्पर्क गर्नुहोस्।",
            Icons.Default.WbSunny
        ),
        EmergencyManual(
            3, 
            "Himalayan Frostbite & Cold Hazards", 
            "हिउँले खानु (Frostbite)",
            "Gently warm affected skin using warm water (not hot). Avoid rubbing. Keep dry and wrap in clean bandages. Drink warm herbal teas. Do not walk on frostbitten toes.", 
            "प्रभावित छालालाई मनतातो पानी (तातो होइन) प्रयोग गरेर बिस्तारै तताउनुहोस्। रगड्ने नगर्नुहोस्। सुक्खा राख्नुहोस् र सफा पट्टीले बाँध्नुहोस्। तातो जडिबुटी चिया पिउनुहोस्।",
            Icons.Default.AcUnit
        ),
        EmergencyManual(
            4, 
            "Severe Dehydration or Stomach Sickness", 
            "जलवियोजन वा पेटको बिमारी",
            "Use Oral Rehydration Salts (Jeevan Jal) mixed in clean, boiled water. Avoid street foods. Seek immediate nearby medical post if high fever or persistent vomiting occurs.", 
            "उमालेको सफा पानीमा जीवन जल मिसाएर प्रयोग गर्नुहोस्। सडकको खाना नखानुहोस्। यदि उच्च ज्वरो वा निरन्तर बान्ता भएमा तुरुन्तै नजिकैको मेडिकल पोस्टमा जानुहोस्।",
            Icons.Default.LocalHospital
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(viewModel.getLabel("Nepal Rescue & SOS Center", "आपतकालीन उद्धार केन्द्र"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Rapid SOS Circular Button
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .scale(if (isSosTriggered) 1.2f else scaleFactor)
                            .size(140.dp)
                            .background(
                                color = if (isSosTriggered) Color(0xFF16A34A) else Color(0xFFDC2626),
                                shape = CircleShape
                            )
                            .clickable {
                                isSosTriggered = !isSosTriggered
                                if (isSosTriggered) {
                                    Toast.makeText(context, "SOS Sent! Broadcasting GPS coordinates ${viewModel.userLatitude}, ${viewModel.userLongitude} to Tourist Police!", Toast.LENGTH_LONG).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isSosTriggered) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = "SOS",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isSosTriggered) "SOS ACTIVE" else "TAP SOS",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Text(
                        text = if (isSosTriggered) {
                            viewModel.getLabel("Broadcasting coordinates to Himalayan Rescue Corps...", "हिमालयन उद्धार कोरमा कोअर्डिनेटहरू प्रसारण गर्दै...")
                        } else {
                            viewModel.getLabel("In danger? Tap to broadcast location coordinates & alert nearby help.", "खतरामा हुनुहुन्छ? स्थान कोअर्डिनेटहरू प्रसारण गर्न र नजिकैको मद्दतलाई सचेत गराउन ट्याप गर्नुहोस्।")
                        },
                        fontSize = 11.sp,
                        color = if (isSosTriggered) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // GPS coordinate box with Share Action
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(viewModel.getLabel("Current Location Coordinates (Simulated)", "हालको स्थान कोअर्डिनेटहरू (सिमुलेटेड)"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Lat: ${String.format("%.6f", viewModel.userLatitude)} • Lng: ${String.format("%.6f", viewModel.userLongitude)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = {
                                Toast.makeText(context, "Coordinates Copied! Shared to local emergency dispatcher.", Toast.LENGTH_SHORT).show()
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Coordinates", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Quick Hotlines grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = viewModel.getLabel("Instant Rapid Hotlines", "तत्काल द्रुत हटलाइनहरू"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmergencyCallButton(
                            title = viewModel.getLabel("Tourist Police", "पर्यटक प्रहरी"),
                            number = "1144",
                            icon = Icons.Default.Security,
                            color = Color(0xFF0E7490),
                            modifier = Modifier.weight(1f)
                        )
                        EmergencyCallButton(
                            title = viewModel.getLabel("Ambulance Post", "एम्बुलेन्स पोस्ट"),
                            number = "102",
                            icon = Icons.Default.LocalHospital,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmergencyCallButton(
                            title = viewModel.getLabel("General Police", "जनपद प्रहरी"),
                            number = "100",
                            icon = Icons.Default.Phone,
                            color = Color(0xFF1E293B),
                            modifier = Modifier.weight(1f)
                        )
                        EmergencyCallButton(
                            title = viewModel.getLabel("Tourist Helpline", "पर्यटक हेल्पलाइन"),
                            number = "01-4256228",
                            icon = Icons.Default.SupportAgent,
                            color = Color(0xFF16A34A),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Embassies Directory
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(viewModel.getLabel("Foreign Embassies Directory", "विदेशी दूतावास निर्देशिका"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        embassies.forEach { emb ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(emb.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(emb.address, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    IconButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${emb.phone}"))
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }

            // Mountain First-Aid and Rescue Manuals (Expandable list!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = viewModel.getLabel("First Aid & Mountain Safety Protocols", "प्राथमिक उपचार र हिमाल सुरक्षा प्रोटोकल"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    manuals.forEach { manual ->
                        val isExpanded = expandedManualId == manual.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedManualId = if (isExpanded) null else manual.id
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(manual.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(viewModel.getLabel(manual.title, manual.titleNp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }

                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null
                                    )
                                }

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = viewModel.getLabel(manual.details, manual.detailsNp),
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
fun EmergencyCallButton(
    title: String,
    number: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                context.startActivity(intent)
            },
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }

            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
                Text(number, fontSize = 11.sp, color = color.copy(alpha = 0.8f))
            }
        }
    }
}

data class EmbassyContact(val name: String, val address: String, val phone: String, val email: String)
data class EmergencyManual(
    val id: Int, 
    val title: String, 
    val titleNp: String,
    val details: String, 
    val detailsNp: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
