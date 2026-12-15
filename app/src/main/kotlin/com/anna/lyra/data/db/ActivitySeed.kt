package com.anna.lyra.data.db

import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource

/**
 * Встроенные активности, которыми заполняется база при первом запуске.
 *
 * Идентификаторы фиксированные: по ним записи обновляются, а не создаются заново,
 * поэтому пользовательские правки встроенных активностей не теряются.
 */
object ActivitySeed {

  val builtIn: List<ActivityEntity> = listOf(
    ActivityEntity(
      id = 1,
      title = "Размять плечи",
      description = "Поднимите плечи к ушам, задержитесь и опустите. Повторите пару раз.",
      duration = 1,
      category = ActivityCategory.MOVEMENT,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 2,
      title = "Посмотреть в окно",
      description = "Отойдите от экрана и найдите за окном что-нибудь интересное.",
      duration = 2,
      category = ActivityCategory.REST,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 3,
      title = "Выпить воды",
      description = "Налейте себе воды и выпейте половину стакана не спеша.",
      duration = 1,
      category = ActivityCategory.SELF_CARE,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 4,
      title = "Приготовить чай",
      description = "Поставьте чайник и дайте ему закипеть. Можно подумать о чём-нибудь приятном.",
      duration = 5,
      category = ActivityCategory.SELF_CARE,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 5,
      title = "Послушать любимую песню",
      description = "Включите трек, который всегда улучшает настроение, и послушайте его до конца.",
      duration = 4,
      category = ActivityCategory.SWITCHING,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 6,
      title = "Ненадолго пройтись",
      description = "Выйдите на свежий воздух и пройдите пару кругов без телефона в руках.",
      duration = 10,
      category = ActivityCategory.MOVEMENT,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 7,
      title = "Дать глазам отдохнуть",
      description = "Закройте глаза и посмотрите вдаль минуту, не заставляя себя ни о чём думать.",
      duration = 1,
      category = ActivityCategory.REST,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 8,
      title = "Потрогать приятную на ощупь ткань",
      description = "Найдите что-нибудь мягкое и тактильное: плед, шарф, рукав свитера.",
      duration = 2,
      category = ActivityCategory.SENSORY,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 9,
      title = "Отложить телефон и сменить обстановку",
      description = "Положите телефон экраном вниз и перейдите в другую комнату.",
      duration = 3,
      category = ActivityCategory.SWITCHING,
      source = ActivitySource.BUILT_IN,
    ),
    ActivityEntity(
      id = 10,
      title = "Немного полежать",
      description = "Устройтесь поудобнее и положите руки на грудь. Пять спокойных вдохов.",
      duration = 10,
      category = ActivityCategory.REST,
      source = ActivitySource.BUILT_IN,
    ),
  )
}
