package com.gorman.ourmemoryapp.ui.details.models

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.gorman.ourmemoryapp.R

enum class Reward(
    val id: Int,
    @param:DrawableRes val iconRes: Int,
    @param:StringRes val nameRes: Int,
    val imageUrl: String? = null,
    val imageSource: String? = null
) {
    RED_BANNER(1, R.drawable.red_znamya, R.string.red_znamya),
    SUVOROV_FIRST(2, R.drawable.suvorov_1, R.string.suvorov_1),
    SUVOROV_SECOND(3, R.drawable.suvorov_1, R.string.suvorov_2),
    LENIN(4, R.drawable.lenin, R.string.lenin),
    HERO_USSR(5, R.drawable.geroj_sssr, R.string.geroj_sssr),
    PARTISAN(6, R.drawable.partizan, R.string.partizan),
    VICTORY_OVER_GERMANY(7, R.drawable.za_pobedu_germany, R.string.za_pobedu_germany),
    PATRIOTIC_WAR(8, R.drawable.otech_war, R.string.otech_war),
    RED_STAR(9, R.drawable.red_star, R.string.red_star),
    BADGE_OF_HONOUR(10, R.drawable.orden_znak_pocheta, R.string.orden_znak_pocheta),
    FOR_COURAGE(11, R.drawable.za_otvagu, R.string.za_otvagu),
    PEOPLES_ARTIST(12, R.drawable.narodny_artist, R.string.narodny_artist),
    FOR_BATTLE_MERIT(
        13,
        R.drawable.reward_placeholder,
        R.string.for_battle_merit,
        "https://upload.wikimedia.org/wikipedia/commons/a/a0/Medal_for_Merit_in_Combat.jpg",
        "https://commons.wikimedia.org/wiki/File:Medal_for_Merit_in_Combat.jpg"
    ),
    FRANCYSK_SKARYNA(
        14,
        R.drawable.reward_placeholder,
        R.string.francysk_skaryna,
        "https://upload.wikimedia.org/wikipedia/commons/f/f9/Franciska_Skaryny_-_medal_Bielarusi.jpg",
        "https://commons.wikimedia.org/wiki/File:Franciska_Skaryny_-_medal_Bielarusi.jpg"
    ),
    TWENTY_YEARS_RED_ARMY(
        15,
        R.drawable.reward_placeholder,
        R.string.twenty_years_red_army,
        "https://upload.wikimedia.org/wikipedia/commons/1/18/Medal_%C2%AB20_Years_Since_the_Creation_" +
            "of_the_Worker%27s_and_Peasants%27_Red_Army%C2%BB.jpg",
        "https://commons.wikimedia.org/wiki/File:Medal_%C2%AB20_Years_Since_the_Creation_" +
            "of_the_Worker%27s_and_Peasants%27_Red_Army%C2%BB.jpg"
    ),
    DEFENCE_OF_CAUCASUS(
        16,
        R.drawable.reward_placeholder,
        R.string.defence_of_caucasus,
        "https://upload.wikimedia.org/wikipedia/commons/6/69/Medal_defense_of_Caucasus.jpg",
        "https://commons.wikimedia.org/wiki/File:Medal_defense_of_Caucasus.jpg"
    ),
    LABOUR_RED_BANNER(
        17,
        R.drawable.reward_placeholder,
        R.string.labour_red_banner,
        "https://upload.wikimedia.org/wikipedia/commons/thumb/4/40/Order_of_Red_Banner_of_Labor.svg/" +
            "250px-Order_of_Red_Banner_of_Labor.svg.png",
        "https://commons.wikimedia.org/wiki/File:Order_of_Red_Banner_of_Labor.svg"
    ),
    VICTORY_OVER_JAPAN(
        18,
        R.drawable.reward_placeholder,
        R.string.victory_over_japan,
        "https://upload.wikimedia.org/wikipedia/commons/f/f9/Victory_Against_Japan_OBVERSE.jpg",
        "https://commons.wikimedia.org/wiki/File:Victory_Against_Japan_OBVERSE.jpg"
    ),
    DEFENCE_OF_MINSK(19, R.drawable.reward_placeholder, R.string.defence_of_minsk),
    MERITORIOUS_LABOUR(
        20,
        R.drawable.reward_placeholder,
        R.string.meritorious_labour,
        "https://upload.wikimedia.org/wikipedia/commons/9/97/Medal_For_Valiant_Labour_during_the_Great_Patr" +
            "iotic_War_1941-1945_OBVERSE.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_conten" +
            "t=original",
        "https://commons.wikimedia.org/wiki/File:Medal_For_Valiant_Labour_during_the_Great_Patriotic_War_19" +
            "41-1945_OBVERSE.jpg"
    ),
    THIRTY_YEARS_SOVIET_ARMY_NAVY(
        21,
        R.drawable.reward_placeholder,
        R.string.thirty_years_soviet_army_navy,
        "https://upload.wikimedia.org/wikipedia/commons/7/7b/30YSAF.jpg?utm_source=commons.wikimedia.org&ut" +
            "m_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:30YSAF.jpg"
    ),
    PARTISAN_FIRST(
        22,
        R.drawable.reward_placeholder,
        R.string.partisan_first,
        "https://upload.wikimedia.org/wikipedia/commons/2/21/Medal_Partisan_of_the_Patriotic_War_1st_class_" +
            "OBVERSE.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Medal_Partisan_of_the_Patriotic_War_1st_class_OBVERSE.jpg"
    ),
    DEFENCE_OF_MOSCOW(
        23,
        R.drawable.reward_placeholder,
        R.string.defence_of_moscow,
        "https://upload.wikimedia.org/wikipedia/commons/0/05/Defense_of_Moscow_OBVERSE.jpg?utm_source=commo" +
            "ns.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Defense_of_Moscow_OBVERSE.jpg"
    ),
    DEFENCE_OF_ODESSA(
        24,
        R.drawable.reward_placeholder,
        R.string.defence_of_odessa,
        "https://upload.wikimedia.org/wikipedia/commons/f/f2/Defence_of_Odessa_OBVERSE.jpg?utm_source=commo" +
            "ns.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Defence_of_Odessa_OBVERSE.jpg"
    ),
    GEORGE_CROSS_SECOND(
        25,
        R.drawable.reward_placeholder,
        R.string.george_cross_second,
        "https://upload.wikimedia.org/wikipedia/commons/6/64/Georg_Crest_2nd_degree_both_sides.jpg?utm_sour" +
            "ce=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Georg_Crest_2nd_degree_both_sides.jpg"
    ),
    GEORGE_CROSS_THIRD(
        26,
        R.drawable.reward_placeholder,
        R.string.george_cross_third,
        "https://upload.wikimedia.org/wikipedia/commons/7/72/Cross_of_St_George_3rd_class.jpg?utm_source=co" +
            "mmons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Cross_of_St_George_3rd_class.jpg"
    ),
    GEORGE_CROSS_FOURTH(
        27,
        R.drawable.reward_placeholder,
        R.string.george_cross_fourth,
        "https://upload.wikimedia.org/wikipedia/commons/b/be/Georg_Crest_4th_degree_both_sides.jpg?utm_sour" +
            "ce=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Georg_Crest_4th_degree_both_sides.jpg"
    ),
    KUTUZOV_FIRST(
        28,
        R.drawable.reward_placeholder,
        R.string.kutuzov_first,
        "https://upload.wikimedia.org/wikipedia/commons/3/39/OrderOfKutuzov1st.jpg?utm_source=commons.wikim" +
            "edia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:OrderOfKutuzov1st.jpg"
    ),
    DEFENCE_OF_STALINGRAD(
        29,
        R.drawable.reward_placeholder,
        R.string.defence_of_stalingrad,
        "https://upload.wikimedia.org/wikipedia/commons/d/dc/Defense_of_Stalingrad_OBVERSE.jpg?utm_source=c" +
            "ommons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Defense_of_Stalingrad_OBVERSE.jpg"
    ),
    CAPTURE_OF_BUDAPEST(
        30,
        R.drawable.reward_placeholder,
        R.string.capture_of_budapest,
        "https://upload.wikimedia.org/wikipedia/commons/4/4f/Capture_of_Budapest_OBVERSE.jpg?utm_source=com" +
            "mons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Capture_of_Budapest_OBVERSE.jpg"
    ),
    CAPTURE_OF_VIENNA(
        31,
        R.drawable.reward_placeholder,
        R.string.capture_of_vienna,
        "https://upload.wikimedia.org/wikipedia/commons/3/33/Capture_of_Vienna_OBVERSE.jpg?utm_source=commo" +
            "ns.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Capture_of_Vienna_OBVERSE.jpg"
    ),
    BOHDAN_KHMELNYTSKY_FIRST(
        32,
        R.drawable.reward_placeholder,
        R.string.bohdan_khmelnytsky_first,
        "https://upload.wikimedia.org/wikipedia/commons/a/a4/Order_of_Bogdan_Khmelnitskiy_1st_Class.png?utm" +
            "_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Order_of_Bogdan_Khmelnitskiy_1st_Class.png"
    ),
    PATRIOTIC_WAR_FIRST(
        33,
        R.drawable.reward_placeholder,
        R.string.patriotic_war_first,
        "https://upload.wikimedia.org/wikipedia/commons/1/1c/Order_of_the_Patriotic_War_%281st_class%29.png" +
            "?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Order_of_the_Patriotic_War_(1st_class).png"
    ),
    PATRIOTIC_WAR_SECOND(
        34,
        R.drawable.reward_placeholder,
        R.string.patriotic_war_second,
        "https://upload.wikimedia.org/wikipedia/commons/6/60/OPatWar_2nd.jpg?utm_source=commons.wikimedia.o" +
            "rg&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:OPatWar_2nd.jpg"
    ),
    ALEXANDER_NEVSKY(
        35,
        R.drawable.reward_placeholder,
        R.string.alexander_nevsky,
        "https://upload.wikimedia.org/wikipedia/commons/a/a8/Sasha_Nevsky.jpg?utm_source=commons.wikimedia." +
            "org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Sasha_Nevsky.jpg"
    ),
    HONORARY_RAILWAY_WORKER(
        36,
        R.drawable.reward_placeholder,
        R.string.honorary_railway_worker,
        "https://upload.wikimedia.org/wikipedia/commons/6/63/%D0%97%D0%BD%D0%B0%D0%BA-_%D0%9F%D0%BE%D1%87%D" +
            "0%B5%D1%82%D0%BD%D0%BE%D0%BC%D1%83_%D0%B6%D0%B5%D0%BB%D0%B5%D0%B7%D0%BD%D0%BE%D0%B4%D0%BE%D1%80%D0" +
            "%BE%D0%B6%D0%BD%D0%B8%D0%BA%D1%83.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_" +
            "content=original",
        "https://commons.wikimedia.org/wiki/File:%D0%97%D0%BD%D0%B0%D0%BA-_%D0%9F%D0%BE%D1%87%D0%B5%D1%82%D" +
            "0%BD%D0%BE%D0%BC%D1%83_%D0%B6%D0%B5%D0%BB%D0%B5%D0%B7%D0%BD%D0%BE%D0%B4%D0%BE%D1%80%D0%BE%D0%B6%D0" +
            "%BD%D0%B8%D0%BA%D1%83.jpg"
    ),
    SAINT_ANNA(37, R.drawable.reward_placeholder, R.string.saint_anna),
    SAINT_STANISLAUS(38, R.drawable.reward_placeholder, R.string.saint_stanislaus),
    SAINT_VLADIMIR(39, R.drawable.reward_placeholder, R.string.saint_vladimir),
    LEGION_OF_HONOUR(40, R.drawable.reward_placeholder, R.string.legion_of_honour),
    SAINTS_MAURICE_AND_LAZARUS(41, R.drawable.reward_placeholder, R.string.saints_maurice_and_lazarus),
    DEFENCE_OF_LENINGRAD(
        42,
        R.drawable.reward_placeholder,
        R.string.defence_of_leningrad,
        "https://upload.wikimedia.org/wikipedia/commons/4/49/Defence_of_Leningrad_OBVERSE.jpg?utm_source=co" +
            "mmons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Defence_of_Leningrad_OBVERSE.jpg"
    ),
    LENINGRAD_250TH_ANNIVERSARY(
        43,
        R.drawable.reward_placeholder,
        R.string.leningrad_250th_anniversary,
        "https://upload.wikimedia.org/wikipedia/commons/e/e8/Medal250Leningrad.jpg?utm_source=commons.wikim" +
            "edia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:Medal250Leningrad.jpg"
    ),
    LENIN_BIRTH_CENTENARY(
        44,
        R.drawable.reward_placeholder,
        R.string.lenin_birth_centenary,
        "https://upload.wikimedia.org/wikipedia/commons/4/41/100_years_Lenin_OBVERSE.jpg?utm_source=commons" +
            ".wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:100_years_Lenin_OBVERSE.jpg"
    ),
    TWENTY_YEARS_OF_VICTORY(
        45,
        R.drawable.reward_placeholder,
        R.string.twenty_years_of_victory,
        "https://upload.wikimedia.org/wikipedia/commons/1/14/20yearsvictory.jpg?utm_source=commons.wikimedi" +
            "a.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:20yearsvictory.jpg"
    ),
    THIRTY_YEARS_OF_VICTORY(
        46,
        R.drawable.reward_placeholder,
        R.string.thirty_years_of_victory,
        "https://upload.wikimedia.org/wikipedia/commons/8/8e/30yearsvictory.jpg?utm_source=commons.wikimedi" +
            "a.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:30yearsvictory.jpg"
    ),
    FORTY_YEARS_OF_VICTORY(
        47,
        R.drawable.reward_placeholder,
        R.string.forty_years_of_victory,
        "https://upload.wikimedia.org/wikipedia/commons/5/57/40yearsvictory.jpg?utm_source=commons.wikimedi" +
            "a.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:40yearsvictory.jpg"
    ),
    VETERAN_OF_USSR_ARMED_FORCES(
        48,
        R.drawable.reward_placeholder,
        R.string.veteran_of_ussr_armed_forces,
        "https://upload.wikimedia.org/wikipedia/commons/6/62/MVeterVSA.jpg?utm_source=commons.wikimedia.org" +
            "&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:MVeterVSA.jpg"
    ),
    FORTY_YEARS_USSR_ARMED_FORCES(
        49,
        R.drawable.reward_placeholder,
        R.string.forty_years_ussr_armed_forces,
        "https://upload.wikimedia.org/wikipedia/commons/9/97/40_years_armed_forces_of_the_USSR_OBVERSE.jpg?" +
            "utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:40_years_armed_forces_of_the_USSR_OBVERSE.jpg"
    ),
    FIFTY_YEARS_USSR_ARMED_FORCES(
        50,
        R.drawable.reward_placeholder,
        R.string.fifty_years_ussr_armed_forces,
        "https://upload.wikimedia.org/wikipedia/commons/9/95/50_years_armed_forces_of_the_USSR_OBVERSE.jpg?" +
            "utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:50_years_armed_forces_of_the_USSR_OBVERSE.jpg"
    ),
    SIXTY_YEARS_USSR_ARMED_FORCES(
        51,
        R.drawable.reward_placeholder,
        R.string.sixty_years_ussr_armed_forces,
        "https://upload.wikimedia.org/wikipedia/commons/9/92/60YSAF.jpg?utm_source=commons.wikimedia.org&ut" +
            "m_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:60YSAF.jpg"
    ),
    MOSCOW_800TH_ANNIVERSARY(
        52,
        R.drawable.reward_placeholder,
        R.string.moscow_800th_anniversary,
        "https://upload.wikimedia.org/wikipedia/commons/c/c3/800th_anniversary_of_Moscow_OBVERSE.jpg?utm_so" +
            "urce=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=original",
        "https://commons.wikimedia.org/wiki/File:800th_anniversary_of_Moscow_OBVERSE.jpg"
    );

    companion object {
        fun fromId(id: Int) = entries.firstOrNull { it.id == id }
    }
}
