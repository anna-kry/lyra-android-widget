package com.anna.lyra.data

import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.RestActivity

/**
 * Встроенный каталог активностей.
 *
 * Пока это тестовый набор без хранилища. Когда появится DataStore, каталог можно будет
 * расширить пользовательскими активностями, не меняя остальной код.
 */
object ActivityCatalog {

  val activities: List<RestActivity> = listOf(
    RestActivity(
      id = 1,
      title = "Размять плечи",
      description = "Поднимите плечи к ушам, задержитесь и опустите. Повторите пару раз.",
      duration = 1,
      category = ActivityCategory.MOVEMENT,
    ),
    RestActivity(
      id = 2,
      title = "Посмотреть в окно",
      description = "Отойдите от экрана и найдите за окном что-нибудь интересное.",
      duration = 2,
      category = ActivityCategory.REST,
    ),
    RestActivity(
      id = 3,
      title = "Выпить воды",
      description = "Налейте себе воды и выпейте половину стакана не спеша.",
      duration = 1,
      category = ActivityCategory.SELF_CARE,
    ),
    RestActivity(
      id = 4,
      title = "Приготовить чай",
      description = "Поставьте чайник и дайте ему закипеть. Можно подумать о чём-нибудь приятном.",
      duration = 5,
      category = ActivityCategory.SELF_CARE,
    ),
    RestActivity(
      id = 5,
      title = "Послушать любимую песню",
      description = "Включите трек, который всегда улучшает настроение, и послушайте его до конца.",
      duration = 4,
      category = ActivityCategory.SWITCHING,
    ),
    RestActivity(
      id = 6,
      title = "Ненадолго пройтись",
      description = "Выйдите на свежий воздух и пройдите пару кругов без телефона в руках.",
      duration = 10,
      category = ActivityCategory.MOVEMENT,
    ),
    RestActivity(
      id = 7,
      title = "Дать глазам отдохнуть",
      description = "Закройте глаза и посмотрите вдаль минуту, не заставляя себя ни о чём думать.",
      duration = 1,
      category = ActivityCategory.REST,
    ),
    RestActivity(
      id = 8,
      title = "Потрогать приятную на ощупь ткань",
      description = "Найдите что-нибудь мягкое и тактильное: плед, шарф, рукав свитера.",
      duration = 2,
      category = ActivityCategory.SENSORY,
    ),
    RestActivity(
      id = 9,
      title = "Отложить телефон и сменить обстановку",
      description = "Положите телефон экраном вниз и перейдите в другую комнату.",
      duration = 3,
      category = ActivityCategory.SWITCHING,
    ),
    RestActivity(
      id = 10,
      title = "Немного полежать",
      description = "Устройтесь поудобнее и положите руки на грудь. Пять спокойных вдохов.",
      duration = 10,
      category = ActivityCategory.REST,
    ),
  )
}
