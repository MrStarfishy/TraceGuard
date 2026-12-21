package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BrokerCategory
import com.example.data.model.RiskLevel

@Database(
    entities = [MonitoredIdentifier::class, BrokerEntry::class, PrivacyAlert::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun identifierDao(): IdentifierDao
    abstract fun brokerDao(): BrokerDao
    abstract fun alertDao(): AlertDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "traceguard_vault.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultBrokers(): List<BrokerEntry> = listOf(
            BrokerEntry(
                name = "Whitepages",
                domain = "whitepages.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.whitepages.com/suppression-requests",
                riskLevel = RiskLevel.CRITICAL.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 7,
                notes = "Publishes phone numbers, street addresses, and relatives.",
                instructions = "Search your name and city on Whitepages|Copy your exact profile URL|Open the suppression request portal and paste the URL|Complete the automated phone verification call|Verify listing disappears within 7 days"
            ),
            BrokerEntry(
                name = "Spokeo",
                domain = "spokeo.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.spokeo.com/optout",
                riskLevel = RiskLevel.CRITICAL.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 14,
                notes = "Aggregates emails, street addresses, phone numbers, and social profiles.",
                instructions = "Locate your listing on spokeo.com|Copy the full profile URL|Open spokeo.com/optout and submit your URL + email|Click the confirmation link sent to your email|Re-check after 14 days to confirm removal"
            ),
            BrokerEntry(
                name = "BeenVerified",
                domain = "beenverified.com",
                category = BrokerCategory.BACKGROUND_CHECK.name,
                optOutUrl = "https://www.beenverified.com/app/optout/search",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 10,
                notes = "Background report site listing contact info and past addresses.",
                instructions = "Search your name and state in the opt-out tool|Select your matching record|Enter your email to receive a verification link|Confirm the opt-out email promptly|Mark verifying and check back in 10 days"
            ),
            BrokerEntry(
                name = "PeopleFinders",
                domain = "peoplefinders.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.peoplefinders.com/opt-out",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 14,
                notes = "Public record aggregator showing phones and home history.",
                instructions = "Find your record URL via PeopleFinders search|Submit the profile URL on the opt-out portal|Complete the CAPTCHA verification|Check email if confirmation is requested|Re-check search visibility after 14 days"
            ),
            BrokerEntry(
                name = "Radaris",
                domain = "radaris.com",
                category = BrokerCategory.PUBLIC_RECORDS.name,
                optOutUrl = "https://radaris.com/control/privacy",
                riskLevel = RiskLevel.CRITICAL.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 21,
                notes = "Aggressive scraper that frequently republishes addresses and phones.",
                instructions = "Open the Radaris privacy control page|Enter your full name, city, and state|Select matching profiles to request removal|Send the formal legal deletion letter if listings persist|Follow up after 21 days"
            ),
            BrokerEntry(
                name = "TruthFinder",
                domain = "truthfinder.com",
                category = BrokerCategory.BACKGROUND_CHECK.name,
                optOutUrl = "https://www.truthfinder.com/opt-out",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 14,
                notes = "Managed via PeopleConnect Suppression Center (covers sister sites).",
                instructions = "Open TruthFinder opt-out (PeopleConnect Suppression Center)|Verify your email address|Enter your name and date of birth to locate records|Toggle every matching record to Suppressed|Confirm status after 14 days"
            ),
            BrokerEntry(
                name = "Intelius",
                domain = "intelius.com",
                category = BrokerCategory.BACKGROUND_CHECK.name,
                optOutUrl = "https://www.intelius.com/optout",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 14,
                notes = "Shares PeopleConnect suppression database with TruthFinder.",
                instructions = "Launch the Intelius opt-out portal|Sign in via one-time email verification|Confirm matching records to suppress|Save your confirmation notice|Verify removal across sister sites in 14 days"
            ),
            BrokerEntry(
                name = "TruePeopleSearch",
                domain = "truepeoplesearch.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.truepeoplesearch.com/removal",
                riskLevel = RiskLevel.CRITICAL.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 3,
                notes = "Free lookup site exposing home addresses, emails, and cell numbers.",
                instructions = "Open truepeoplesearch.com/removal|Enter your email and accept terms|Search for your record and click Remove This Record|Open the confirmation email and click the link|Confirm profile is gone in 72 hours"
            ),
            BrokerEntry(
                name = "FastPeopleSearch",
                domain = "fastpeoplesearch.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.fastpeoplesearch.com/optout",
                riskLevel = RiskLevel.CRITICAL.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 3,
                notes = "Fast free lookup exposing direct street address and phone numbers.",
                instructions = "Open fastpeoplesearch.com/optout|Accept terms and search your listing|Click Remove My Record|Verify via the email confirmation link|Recheck listing within 72 hours"
            ),
            BrokerEntry(
                name = "CyberBackgroundChecks",
                domain = "cyberbackgroundchecks.com",
                category = BrokerCategory.BACKGROUND_CHECK.name,
                optOutUrl = "https://www.cyberbackgroundchecks.com/removal",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 5,
                notes = "Frequently indexed by search engines for phone and address lookups.",
                instructions = "Open the removal page and verify your email|Search your exact name and address|Click Remove My Record on matching entries|Click the verification link in your inbox|Confirm removal in 5 days"
            ),
            BrokerEntry(
                name = "PeekYou",
                domain = "peekyou.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.peekyou.com/about/contact/ccpa_optout/do_not_sell/",
                riskLevel = RiskLevel.MEDIUM.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 14,
                notes = "Connects usernames, emails, and public social accounts.",
                instructions = "Search PeekYou for your profile and note the unique ID|Open the PeekYou CCPA opt-out form|Submit your unique listing ID and email|Confirm verification email|Re-check after 14 days"
            ),
            BrokerEntry(
                name = "USPhoneBook",
                domain = "usphonebook.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://www.usphonebook.com/removal",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 3,
                notes = "Reverse phone directory linking phone numbers to home addresses.",
                instructions = "Open usphonebook.com/removal|Enter your email and accept terms|Search by your phone number|Click Remove My Record|Confirm the link sent to your email"
            ),
            BrokerEntry(
                name = "That'sThem",
                domain = "thatsthem.com",
                category = BrokerCategory.PEOPLE_SEARCH.name,
                optOutUrl = "https://thatsthem.com/optout",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 7,
                notes = "Publishes reverse IP, email, phone, and address linkages.",
                instructions = "Open thatsthem.com/optout|Enter your name, email, phone, or address|Submit the opt-out request form|Complete CAPTCHA check|Verify deletion after 7 days"
            ),
            BrokerEntry(
                name = "Acxiom",
                domain = "acxiom.com",
                category = BrokerCategory.MARKETING_BROKER.name,
                optOutUrl = "https://www.acxiom.com/",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 45,
                notes = "Enterprise marketing data broker supplying thousands of downstream firms.",
                instructions = "Open Acxiom US Consumer Opt-Out Portal from their footer|Complete the identity fields requested|Choose Suppress / Do Not Sell|Confirm the verification email|Log 45-day statutory deadline"
            ),
            BrokerEntry(
                name = "LexisNexis",
                domain = "optout.lexisnexis.com",
                category = BrokerCategory.PUBLIC_RECORDS.name,
                optOutUrl = "https://optout.lexisnexis.com/",
                riskLevel = RiskLevel.HIGH.name,
                legalBasis = "CCPA / CPRA",
                estimatedDays = 30,
                notes = "Major commercial risk and public-record aggregator.",
                instructions = "Open optout.lexisnexis.com|Review suppression eligibility options|Submit opt-out request online or call 1-888-497-0011|Save the confirmation number in Notes|Check status after 30 days"
            )
        )
    }
}
