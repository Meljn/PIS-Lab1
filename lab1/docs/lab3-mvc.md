# ЛР3. Диаграммы классов и последовательностей

Диаграмма классов показывает связи между типами в конкретном коммите. Схемы CRUD показывают порядок вызовов в итоговой версии `5b7c09c`.

| Пункт | PNG | Что сверять с кодом |
|---|---|---|
| 1 · `b6176a2` | [Запуск и просмотр](lab3-diagrams/classes-01.png) | `Main`, HTTP-обработчик, карточка и подписка на результат чтения. |
| 2 · `2b1f6e2` | [Добавление](lab3-diagrams/classes-02.png) | `ClientCreateController` разбирает форму и вызывает `addAndSave`. Представление — `ClientCreateView`. |
| 3 · `e46a553` | [Редактирование](lab3-diagrams/classes-03.png) | Появляются `openEdit`, `ClientEditController`, `ClientEditView`, общий разбор POST через `ClientFormInput` и `replaceAndSave`. |
| 4 · `4f57847` | [Общая форма](lab3-diagrams/classes-04.png) | Оба контроллера обращаются к `ClientFormView` и передают ей свои значения. |
| 5 · `44cdfd9` | [Удаление](lab3-diagrams/classes-05.png) | Общий маршрут действия `openClientAction`, контроллер удаления, окно подтверждения и `deleteAndSave`. |
| 6 · `5e4cefe` | [Фильтрация](lab3-diagrams/classes-06.png) | `ClientListQuery` хранит `page` и `prefix`. Декоратор получает `ClientSort.DEFAULT`. |
| 7 · `5b7c09c` | [Сортировка](lab3-diagrams/classes-07.png) | В `ClientListQuery` появляется поле `sort`, выбранное значение передаётся декоратору. |

У класса сверху стоит имя, ниже — избранные поля и методы. `+` означает открытый член, `−` — закрытый, `~` — доступный внутри пакета. Пунктирная стрелка означает зависимость, сплошная — ассоциацию. Пустой треугольник направлен к интерфейсу, который класс реализует. Пустой ромб находится у объекта, хранящего коллекцию. Например, `ObservableClientDetails` хранит `0..*` подписчиков.

Толстая рамка выделяет классы, важные для текущего пункта. На схеме пункта 7 блок PostgreSQL показывает классы из ЛР2. Веб-приложение при запуске создаёт `ClientFileRepository` с `ClientJsonSerializer`.

| Операция | PNG | Как читать |
|---|---|---|
| Read | [Чтение](lab3-diagrams/read.png) | Первый GET показывает таблицу, второй — карточку. Проследи подписку, чтение из исходного репозитория и уведомление. |
| Create | [Добавление](lab3-diagrams/create.png) | GET открывает пустую форму, POST проверяет поля, сохраняет клиента и направляет обратно к списку. |
| Update | [Редактирование](lab3-diagrams/update.png) | GET заполняет форму текущими полями. POST меняет копию клиента и сохраняет её под тем же ID. |
| Delete | [Удаление](lab3-diagrams/delete.png) | GET открывает подтверждение. POST с `confirm=yes` удаляет запись. Отмена возвращает к списку через GET. |

Последовательность читается сверху вниз. Сплошная горизонтальная стрелка показывает вызов, пунктирная — ответ. В рамке `alt` выбирается ветка, условие которой совпало. `{id}` обозначает место для ID любого клиента. Например, при ID 17 браузер подставит `/clients/17/edit`. Фильтр, страница и порядок передаются как параметры запроса.

## Исходник итоговой диаграммы классов

```mermaid
classDiagram
    class HttpHandler {
        <<interface>>
        +handle(exchange)
    }
    class HtmlResponse {
        ~send(exchange, status, html)
        ~redirect(exchange, location)
    }
    class ClientRepository {
        <<interface>>
        +getCount() int
        +getKNShortList(page, size) List~ClientShort~
        +getById(id) Client
        +add(client) long
        +replaceById(id, client) boolean
        +deleteById(id) boolean
    }
    class ClientFileRepository {
        +getById(id) Client
        ~addAndSave(client) long
        ~replaceAndSave(id, client) boolean
        ~deleteAndSave(id) boolean
    }
    class ClientListQuery {
        -int page
        -String prefix
        -ClientSort sort
        ~parse(rawQuery) ClientListQuery
        ~select(repository) ClientRepository
        ~href(path) String
    }
    class ClientSort {
        <<enumeration>>
        DEFAULT
        BY_ID
        LAST_NAME_ASC
        LAST_NAME_DESC
    }
    class ClientWebController {
        +handle(exchange)
        -showList(exchange)
        -openDetails(exchange, pathId)
        -openClientAction(exchange, clientPath)
    }
    class ClientDetailsController {
        ~open(source, id)
        +onClientRead(client)
    }
    class ObservableClientDetails {
        ~subscribe(observer)
        ~read(id)
        ~unsubscribe(observer)
    }
    class Observer {
        <<interface>>
        +onClientRead(client)
    }

    Main ..> ClientWebApp
    ClientWebApp ..> ClientWebController
    ClientWebApp ..> ClientFileRepository
    ClientWebApp ..> ClientJsonSerializer
    ClientWebApp ..> ClientCreateController
    ClientWebApp ..> ClientEditController
    ClientWebApp ..> ClientDeleteController
    ClientWebController ..|> HttpHandler
    ClientWebController --> ClientFileRepository
    ClientWebController ..> ClientListQuery
    ClientListQuery --> ClientSort
    ClientListQuery ..> ClientFileRepositoryDecorator
    ClientWebController --> ClientCreateController
    ClientWebController --> ClientEditController
    ClientWebController --> ClientDeleteController
    ClientWebController ..> ClientDetailsController
    ClientWebController ..> ObservableClientDetails
    ClientWebController ..> ClientHtmlView
    ClientWebController ..> HtmlResponse
    ClientDetailsController ..|> Observer
    ClientDetailsController ..> ObservableClientDetails : подписывается
    ObservableClientDetails o-- "0..*" Observer
    ObservableClientDetails --> ClientRepository : читает по ID
    ClientDetailsController ..> ClientHtmlView
    ClientDetailsController ..> HtmlResponse
    ClientCreateController --> ClientFileRepository
    ClientEditController --> ClientFileRepository
    ClientDeleteController --> ClientFileRepository
    ClientCreateController ..> ClientFormView : пустая форма
    ClientEditController ..> ClientFormView : заполненная форма
    ClientDeleteController ..> ClientDeleteView
    ClientCreateController ..> ClientFormInput
    ClientEditController ..> ClientFormInput
    ClientDeleteController ..> ClientFormInput
    ClientCreateController ..> HtmlResponse
    ClientEditController ..> HtmlResponse
    ClientDeleteController ..> HtmlResponse
    ClientFormView ..> ClientHtmlView
    ClientDeleteView ..> ClientHtmlView
    ClientFileRepository ..|> ClientRepository
    ClientFileRepositoryDecorator ..|> ClientRepository
    ClientFileRepositoryDecorator --> ClientFileRepository
    ClientFileRepositoryDecorator --> ClientSort
    ClientFileRepository --> ClientFileSerializer
    ClientFileRepository o-- "0..*" Client
    ClientJsonSerializer ..|> ClientFileSerializer
    ClientYamlSerializer ..|> ClientFileSerializer
    ClientFileRepository ..> ClientMapper
    ClientFileRepositoryDecorator ..> ClientMapper
    ClientMapper ..> ClientShort
    ClientDbRepositoryAdapter ..|> ClientRepository
    ClientDbRepositoryDecorator ..|> ClientRepository
    ClientDbRepositoryDecorator --> ClientDbRepositoryAdapter
    ClientDbRepositoryAdapter --> ClientDbRepository
    ClientDbRepository --> DatabaseConnectionManager
```

## Исходник Read

```mermaid
sequenceDiagram
    actor Browser as Браузер
    participant Web as ClientWebController
    participant Query as ClientListQuery
    participant Selection as ClientRepository (выборка)
    participant Repo as ClientFileRepository
    participant Details as ClientDetailsController
    participant Source as ObservableClientDetails
    participant View as ClientHtmlView

    Browser->>Web: GET / с параметрами списка
    Web->>Query: parse и select(repository)
    Query-->>Web: Обычный репозиторий или декоратор
    Web->>Selection: getCount() и getKNShortList(page, size)
    Selection-->>Web: Количество и краткие записи страницы
    Web->>View: list(...)
    View-->>Web: HTML таблицы
    Web-->>Browser: 200 OK
    Browser->>Web: GET /clients/{id} в новой вкладке
    Web->>Details: open(source, id)
    Details->>Source: subscribe(this)
    Details->>Source: read(id)
    Source->>Repo: getById(id)
    Repo-->>Source: Client или null
    Source->>Details: onClientRead(client)
    alt Клиент найден
        Details->>View: details(fields, back)
        View-->>Details: HTML карточки
        Details-->>Browser: 200 OK
    else Клиент отсутствует
        Details->>View: message(...)
        View-->>Details: HTML ошибки
        Details-->>Browser: 404 Not Found
    end
    Details-->>Source: Обработчик завершён
    Source-->>Details: read(id) завершён
    Details->>Source: unsubscribe(this) в finally
```

## Исходник Create

```mermaid
sequenceDiagram
    actor Browser as Браузер
    participant Web as ClientWebController
    participant Create as ClientCreateController
    participant Form as ClientFormView
    participant Model as Client
    participant Repo as ClientFileRepository

    Browser->>Web: GET /clients/new с параметрами списка
    Web->>Create: handle(exchange, query)
    Create->>Form: form(..., пустые поля, ...)
    Form-->>Create: HTML формы
    Create-->>Browser: 200 OK
    Browser->>Web: POST /clients/new с данными формы
    Web->>Create: handle(exchange, query)
    Create->>Model: createDraft(...) с проверкой полей
    alt Валидация пройдена
        Model-->>Create: Черновик клиента
        Create->>Repo: addAndSave(client)
        alt Файл сохранён
            Repo-->>Create: Новый ID
            Create-->>Browser: 303 с адресом списка
            Browser->>Web: GET списка с параметрами возврата
        else Ошибка записи
            Repo-->>Create: IOException
            Create->>Form: Введённые поля и сообщение
            Create-->>Browser: 500, окно с ошибкой
        end
    else Данные некорректны
        Model-->>Create: IllegalArgumentException
        Create->>Form: Введённые поля и сообщение
        Create-->>Browser: 422, окно с ошибкой
    end
```

## Исходник Update

```mermaid
sequenceDiagram
    actor Browser as Браузер
    participant Web as ClientWebController
    participant Edit as ClientEditController
    participant Repo as ClientFileRepository
    participant Model as Client
    participant Form as ClientFormView

    Browser->>Web: GET /clients/{id}/edit с параметрами списка
    Web->>Edit: handle(exchange, id, query)
    Edit->>Repo: getById(id)
    Repo-->>Edit: Копия клиента
    Edit->>Form: form(...) со значениями клиента
    Form-->>Edit: HTML заполненной формы
    Edit-->>Browser: 200 OK
    Browser->>Web: POST /clients/{id}/edit с изменёнными данными
    Web->>Edit: handle(exchange, id, query)
    Edit->>Repo: getById(id)
    Repo-->>Edit: Копия для изменения или null
    alt Клиент существует
        Edit->>Model: Применяет поля проверяющими сеттерами
        alt Валидация пройдена
            Edit->>Repo: replaceAndSave(id, client)
            alt Файл сохранён
                Repo-->>Edit: true, ID сохранён
                Edit-->>Browser: 303 с адресом списка
                Browser->>Web: GET списка с параметрами возврата
            else Ошибка записи
                Repo-->>Edit: IOException
                Edit->>Form: Введённые поля и сообщение
                Edit-->>Browser: 500, окно с ошибкой
            end
        else Данные некорректны
            Model-->>Edit: IllegalArgumentException
            Edit->>Form: Введённые поля и сообщение
            Edit-->>Browser: 422, окно с ошибкой
        end
    else Клиент отсутствует
        Edit-->>Browser: 404 Not Found
    end
```

## Исходник Delete

```mermaid
sequenceDiagram
    actor Browser as Браузер
    participant Web as ClientWebController
    participant Delete as ClientDeleteController
    participant Repo as ClientFileRepository
    participant View as ClientDeleteView

    Browser->>Web: GET /clients/{id}/delete с параметрами списка
    Web->>Delete: handle(exchange, id, query)
    Delete->>Repo: getById(id)
    Repo-->>Delete: Копия найденного клиента
    Delete->>View: Имя и ID для подтверждения
    View-->>Delete: HTML окна подтверждения
    Delete-->>Browser: 200 OK
    alt Пользователь подтвердил
        Browser->>Web: POST /clients/{id}/delete с confirm=yes
        Web->>Delete: handle(exchange, id, query)
        Delete->>Repo: getById(id)
        Repo-->>Delete: Client или null
        alt Клиент существует
            Delete->>Repo: deleteAndSave(id)
            alt Файл сохранён
                Repo-->>Delete: true
                Delete-->>Browser: 303 с адресом доступной страницы
                Browser->>Web: GET списка с параметрами возврата
            else Ошибка записи
                Repo-->>Delete: IOException
                Delete->>View: Сообщение об ошибке
                Delete-->>Browser: 500, окно с ошибкой
            end
        else Клиент отсутствует
            Delete-->>Browser: 404 Not Found
        end
    else Пользователь отменил
        Browser->>Web: GET списка с параметрами возврата
    end
```

В Update и Delete показано открытие формы для существующей записи. При отсутствии клиента уже на первом GET контроллер возвращает `404`. Стрелки с HTTP-статусами обозначают ответы, которые контроллер отправляет через `HtmlResponse`. При сохранении в Create, Update и Delete репозиторий обновляет список в памяти после записи JSON. При возврате учитывается число записей под текущим фильтром.
