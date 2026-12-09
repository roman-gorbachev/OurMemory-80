package com.gorman.ourmemoryapp.ui.common.models

import androidx.annotation.StringRes
import com.gorman.ourmemoryapp.R
import kotlinx.collections.immutable.toPersistentSet

enum class VeteranCategory(val value: String, @param:StringRes val labelRes: Int) {
    WAR("War", R.string.heroUSSR),
    ART("Art", R.string.art),
    SCIENCE_EDUCATION("ScienceEducation", R.string.science_education),
    HONORED_INDUSTRY_WORKERS("HonoredIndustryWorkers", R.string.honored_industry_workers),
    PUBLIC_STATESMEN("PublicStatesmen", R.string.public_statesmen),
    HONORED_CULTURE_WORKER("HonoredCultureWorker", R.string.honored_culture_worker),
    PARTISANS_UNDERGROUND("PartisansUnderground", R.string.partisans_underground),
    MILITARY_PERSONNEL("MilitaryPersonnel", R.string.military_personnel),
    HOME_FRONT_WORKERS("HomeFrontWorkers", R.string.home_front_workers);

    companion object {
        val all = entries.toPersistentSet()

        fun matches(value: String, selected: Set<VeteranCategory>, secondaryCategory: String? = null) =
            selected == all || selected.any { it.value == value || it.value == secondaryCategory }
    }
}
