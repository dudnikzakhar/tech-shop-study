# Вихідні файли діаграм вебсистеми PCSTORE

У цьому каталозі зберігаються векторні вихідні файли діаграм у форматі **SVG** (`*.svg`) та їхні растрові експорти у форматі **PNG** (`png/*.png`), використані у пояснювальній записці. Текстові Mermaid-описи ключових схем також наведено в [architecture.md](../architecture.md).

| Рисунок | Вихідний SVG | Експорт PNG | Назва діаграми |
|---|---|---|---|
| Рис. 1.1 | [fig1_1_use_case.svg](fig1_1_use_case.svg) | [png/fig1_1_use_case.png](png/fig1_1_use_case.png) | UML-діаграма прецедентів користувачів |
| Рис. 2.1 | [fig2_1_algo_validation.svg](fig2_1_algo_validation.svg) | [png/fig2_1_algo_validation.png](png/fig2_1_algo_validation.png) | Блок-схема перевірки запиту на оформлення замовлення |
| Рис. 2.2 | [fig2_2_algo_atomic.svg](fig2_2_algo_atomic.svg) | [png/fig2_2_algo_atomic.png](png/fig2_2_algo_atomic.png) | Блок-схема атомарної транзакції оформлення замовлення |
| Рис. 3.1 | [fig3_1_ui_states.svg](fig3_1_ui_states.svg) | [png/fig3_1_ui_states.png](png/fig3_1_ui_states.png) | Карта станів інтерфейсу основного сценарію покупки |
| Рис. 3.2 | [fig3_2_logical_view.svg](fig3_2_logical_view.svg) | [png/fig3_2_logical_view.png](png/fig3_2_logical_view.png) | Структурна схема вебсистеми (Logical View) |
| Рис. 3.3 | [fig3_3_deployment_view.svg](fig3_3_deployment_view.svg) | [png/fig3_3_deployment_view.png](png/fig3_3_deployment_view.png) | UML-діаграма розгортання (Deployment View) |
| Рис. 3.4 | [fig3_4_design_layers.svg](fig3_4_design_layers.svg) | [png/fig3_4_design_layers.png](png/fig3_4_design_layers.png) | Розподіл відповідальності між шарами (Design View) |
| Рис. 3.5 | [fig3_5_sequence_order.svg](fig3_5_sequence_order.svg) | [png/fig3_5_sequence_order.png](png/fig3_5_sequence_order.png) | UML-діаграма послідовності оформлення замовлення |
| Рис. 3.6 | [fig3_6_order_states.svg](fig3_6_order_states.svg) | [png/fig3_6_order_states.png](png/fig3_6_order_states.png) | UML-діаграма станів замовлення (`OrderStatus`) |
| Рис. 3.7 | [fig3_7_er_model.svg](fig3_7_er_model.svg) | [png/fig3_7_er_model.png](png/fig3_7_er_model.png) | ER-модель даних (`V1__init_schema.sql`) |
| Рис. 3.8 | [fig3_8_domain_classes.svg](fig3_8_domain_classes.svg) | [png/fig3_8_domain_classes.png](png/fig3_8_domain_classes.png) | Діаграма основних доменних класів |
| Рис. 3.9 | [fig3_9_dto_structures.svg](fig3_9_dto_structures.svg) | [png/fig3_9_dto_structures.png](png/fig3_9_dto_structures.png) | Подання структур передавання даних (DTO) |
| Рис. 4.1 | [fig4_1_key_classes.svg](fig4_1_key_classes.svg) | [png/fig4_1_key_classes.png](png/fig4_1_key_classes.png) | Діаграма ключових класів модуля оформлення замовлень |
| Рис. 5.1 | [fig5_1_load_chart.svg](fig5_1_load_chart.svg) | [png/fig5_1_load_chart.png](png/fig5_1_load_chart.png) | Результати навантажувального тестування (p50/p95/p99, RPS) |
| Рис. 5.2 | [fig5_2_volume_chart.svg](fig5_2_volume_chart.svg) | [png/fig5_2_volume_chart.png](png/fig5_2_volume_chart.png) | Порівняння швидкодії SQL при зростанні обсягу даних |
