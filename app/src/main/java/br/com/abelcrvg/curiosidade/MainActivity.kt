package br.com.abelcrvg.curiosidade

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.abelcrvg.curiosidade.billing.BillingManager
import br.com.abelcrvg.curiosidade.billing.PremiumPlan
import br.com.abelcrvg.curiosidade.billing.PremiumProduct
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF1A1F36)
private val Purple = Color(0xFF6B4EFF)
private val PurpleDark = Color(0xFF4A2FDB)
private val Teal = Color(0xFF19B7A5)
private val Cream = Color(0xFFF7F6FF)
private val Paper = Color(0xFFFFFFFF)
private val Muted = Color(0xFF6E7286)
private val Gold = Color(0xFFFFC766)

// Assinatura desligada durante os testes. Para religar o Premium
// (Google Play Billing), mude para true — nenhum código de cobrança
// foi apagado e o bloqueio volta a valer automaticamente.
private const val PREMIUM_ENABLED = false
private val SoftPurple = Color(0xFFEDE8FF)
private val SoftTeal = Color(0xFFE2F8F4)
data class Topic(val name: String, val emoji: String, val blurb: String, val color: Long)
data class ArticleSection(val heading: String, val body: List<String>)
data class Article(
    val id: Int,
    val title: String,
    val category: String,
    val minutes: Int,
    val emoji: String,
    val hook: String,
    val sections: List<ArticleSection>,
    val takeaways: List<String>,
    val sources: List<String> = emptyList(),
    val funFact: String = "",
    val visualCaption: String = "",
    val premium: Boolean = false
)
data class QuizQuestion(val prompt: String, val options: List<String>, val answer: String)
data class Profile(
    val name: String = "",
    val interests: Set<String> = emptySet(),
    val premium: Boolean = false,
    val onboardingDone: Boolean = false
)
data class Progress(
    val read: Set<String> = emptySet(),
    val quizDone: Set<String> = emptySet(),
    val saved: Set<String> = emptySet(),
    val streak: Int = 0,
    val lastDay: String = "",
    val activeDays: Set<String> = emptySet(),
    val dailyPoints: Int = 0,
    val pointsDay: String = ""
)

private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
private fun yesterdayKey(): String {
    val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun recordActivity(progress: Progress, today: String = todayKey(), yesterday: String = yesterdayKey()): Progress {
    val streak = when {
        progress.lastDay == today -> progress.streak.coerceAtLeast(1)
        progress.lastDay == yesterday -> progress.streak.coerceAtLeast(0) + 1
        else -> 1
    }
    return progress.copy(
        activeDays = progress.activeDays + today,
        streak = streak,
        lastDay = today
    )
}

data class DayMark(val key: String, val label: String, val active: Boolean, val today: Boolean)

private fun lastSevenDays(progress: Progress): List<DayMark> {
    val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFormat = SimpleDateFormat("EEEEEE", Locale("pt", "BR"))
    val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
    val today = todayKey()
    return (0..6).map {
        val key = dayFormat.format(calendar.time)
        val label = labelFormat.format(calendar.time)
            .replace(".", "")
            .take(3)
            .replaceFirstChar { it.uppercaseChar() }
        val mark = DayMark(key, label, key in progress.activeDays, key == today)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        mark
    }
}

private fun articleOfTheDay(premium: Boolean): Article {
    val unlocked = !PREMIUM_ENABLED || premium
    val pool = if (unlocked) articles else articles.filter { !it.premium }
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return pool[Math.floorMod(day, pool.size)]
}

private const val TERMS_URL = "https://github.com/abelcrvg/Curiosidade-app/blob/main/docs/terms.md"
private const val PRIVACY_URL = "https://github.com/abelcrvg/Curiosidade-app/blob/main/docs/privacy.md"

private val sourceHints = mapOf(
    "Ciência" to listOf("NASA Science", "Encyclopaedia Britannica"),
    "Espaço" to listOf("NASA", "ESA"),
    "História" to listOf("Smithsonian Magazine", "Encyclopaedia Britannica"),
    "Natureza" to listOf("National Geographic", "WWF"),
    "Corpo humano" to listOf("NIH", "Mayo Clinic"),
    "Tecnologia" to listOf("MIT Technology Review", "IEEE Spectrum"),
    "Mundo" to listOf("BBC Travel", "The Guardian"),
    "Oceanos" to listOf("NOAA Ocean Service", "Woods Hole Oceanographic Institution"),
    "Mente" to listOf("American Psychological Association", "Scientific American"),
    "Mistérios" to listOf("Smithsonian Magazine", "NASA"),
    "Artes" to listOf("Encyclopaedia Britannica", "The Metropolitan Museum of Art"),
    "Esportes" to listOf("BBC Sport", "Olympics.com"),
    "Histórias e Lendas" to listOf("Encyclopaedia Britannica", "Smithsonian Magazine"),
    "Cultura" to listOf("UNESCO", "BBC Culture"),
    "Música" to listOf("Encyclopaedia Britannica", "BBC Music"),
    "Cinema" to listOf("Encyclopaedia Britannica", "British Film Institute")
)

private val topics = listOf(
    Topic("Espaço", "🪐", "Planetas, estrelas e mistérios cósmicos", 0xFF7048E8),
    Topic("Ciência", "🔬", "Como o mundo funciona", 0xFF0CA678),
    Topic("História", "🏛️", "Fatos que mudaram a humanidade", 0xFFA16207),
    Topic("Natureza", "🌿", "Animais, plantas e ecossistemas", 0xFF2F9E44),
    Topic("Corpo humano", "🧠", "A máquina mais incrível que existe", 0xFFE03131),
    Topic("Tecnologia", "🤖", "Invenções e o futuro", 0xFF1971C2),
    Topic("Mundo", "🌍", "Lugares, culturas e países", 0xFF1098AD),
    Topic("Oceanos", "🌊", "O lado profundo do planeta", 0xFF0B7285),
    Topic("Mente", "💡", "Psicologia e comportamento", 0xFFF08C00),
    Topic("Mistérios", "✨", "Perguntas que intrigam", 0xFF9C36B5),
    Topic("Artes", "🎨", "Pintura, escultura e grandes artistas", 0xFFE8590C),
    Topic("Esportes", "⚽", "Futebol, Olimpíadas e grandes jogos", 0xFF2B8A3E),
    Topic("Histórias e Lendas", "📖", "Contos, mitos e lendas do mundo", 0xFF9775FA),
    Topic("Cultura", "🎭", "Festas, tradições e costumes", 0xFFD6336C),
    Topic("Música", "🎵", "Ritmos, sons e grandes artistas", 0xFF1971C2),
    Topic("Cinema", "🎬", "Filmes, bastidores e efeitos", 0xFF5C7CFA)
)

// Cor de cada tema (para os cartões e o leitor). Quando o artigo não
// tiver tema na lista, usa o roxo padrão do app.
private fun topicColorFor(category: String): Color =
    topics.firstOrNull { it.name == category }?.let { Color(it.color) } ?: Purple

private fun topicArticleCount(category: String): Int =
    articles.count { it.category == category }

private fun topicReadCount(category: String, progress: Progress): Int =
    articles.count { it.category == category && it.id.toString() in progress.read }
private val articles = listOf(
    Article(1, "Por que o céu muda de cor no pôr do sol?", "Ciência", 4, "🌅",
        "A mesma luz branca do Sol vira um espetáculo de cores quando cruza a atmosfera em um ângulo diferente.",
        listOf(
            ArticleSection("A viagem da luz", listOf(
                "A luz do Sol parece branca, mas é uma mistura de várias cores. Quando ela entra na atmosfera, encontra moléculas de ar, poeira e gotículas de água.",
                "Durante o dia, a luz atravessa um caminho curto pela atmosfera e o azul se espalha mais — por isso vemos o céu azul.")),
            ArticleSection("Por que fica laranja?", listOf(
                "No pôr do sol, a luz precisa atravessar uma fatia muito maior de atmosfera. O azul se espalha tanto que sobra principalmente o vermelho e o laranja chegando até seus olhos.",
                "Poeira, nuvens e poluição podem intensificar esses tons, criando pores do sol diferentes a cada dia."))
        ),
        listOf("A luz branca contém todas as cores.", "A atmosfera espalha mais o azul.", "No pôr do sol o caminho da luz é maior, deixando tons quentes.")),

    Article(2, "O polvo tem três corações — e isso faz sentido", "Natureza", 5, "🐙",
        "O corpo do polvo parece saído de ficção científica, mas cada detalhe tem uma função prática.",
        listOf(
            ArticleSection("Três corações trabalhando juntos", listOf(
                "Dois corações bombeiam sangue pelas brânquias, onde ele recebe oxigênio. O terceiro coração distribui esse sangue pelo resto do corpo.",
                "Quando o polvo nada rápido, o coração principal chega a parar por alguns instantes — por isso ele prefere rastejar.")),
            ArticleSection("Sangue azul e inteligência", listOf(
                "O sangue do polvo é azul porque usa cobre para transportar oxigênio, em vez de ferro como o nosso.",
                "Seus braços têm neurônios próprios e conseguem explorar o ambiente com certa autonomia, o que ajuda na caça e na camuflagem."))
        ),
        listOf("Dois corações cuidam das brânquias e um do corpo.", "O sangue azul vem da hemocianina rica em cobre.", "Braços com neurônios ajudam o polvo a reagir rápido.")),

    Article(3, "O que aconteceria se você caísse em um buraco negro?", "Espaço", 5, "🕳️",
        "Buracos negros não são aspiradores cósmicos. Mas chegar perto demais seria uma viagem sem volta.",
        listOf(
            ArticleSection("O ponto sem retorno", listOf(
                "Um buraco negro é uma região onde a gravidade é tão forte que nada, nem a luz, consegue escapar depois de cruzar o horizonte de eventos.",
                "De longe, a gravidade de um buraco negro se comporta como a de qualquer objeto com a mesma massa. O perigo está em chegar perto.")),
            ArticleSection("Espaguetificação (sim, é esse o nome)", listOf(
                "Perto de um buraco negro pequeno, a gravidade puxaria seus pés muito mais que sua cabeça, esticando o corpo em um processo chamado espaguetificação.",
                "Em buracos negros supermassivos, a travessia do horizonte poderia ser menos violenta no início — mas ainda não haveria como voltar para contar."))
        ),
        listOf("O horizonte de eventos é o limite sem retorno.", "Buracos negros não sugam tudo à distância.", "A gravidade extrema estica objetos em formas extremas."),
        premium = true),

    Article(4, "Seu cérebro inventa memórias sem pedir permissão", "Mente", 4, "🧩",
        "Lembrar não é como dar play em um vídeo. É mais como reconstruir uma cena toda vez.",
        listOf(
            ArticleSection("Memória não é gravação", listOf(
                "Cada vez que você lembra de algo, o cérebro reconstrói a memória usando pedaços guardados e também o contexto do momento.",
                "Isso significa que detalhes podem mudar com o tempo, mesmo quando você tem certeza absoluta do que aconteceu.")),
            ArticleSection("Por que isso acontece?", listOf(
                "O cérebro prioriza utilidade, não precisão perfeita. Guardar o essencial e preencher lacunas ajuda a tomar decisões rápidas.",
                "Emoções fortes, repetição de histórias e perguntas sugestivas podem alterar o que você acha que lembra."))
        ),
        listOf("Lembrar é reconstruir, não reproduzir.", "Memórias podem mudar ao longo do tempo.", "Confiança não é prova de precisão."),
        premium = true),

    Article(5, "A cidade que ficou 2.000 anos debaixo de cinzas", "História", 5, "🌋",
        "Pompéia foi congelada no tempo por uma erupção — e virou uma janela para o mundo romano.",
        listOf(
            ArticleSection("O dia em que o Vesúvio acordou", listOf(
                "Em 79 d.C., o vulcão Vesúvio entrou em erupção e cobriu Pompéia com cinzas e materiais vulcânicos.",
                "A cidade não foi só destruída: ela foi preservada. Casas, objetos, pinturas e até pães carbonizados sobreviveram sob as cinzas.")),
            ArticleSection("O que Pompéia nos ensina", listOf(
                "Escavações revelaram ruas, lojas, grafites e rotinas do dia a dia romano com um nível de detalhe raro.",
                "Pompéia mostra que história não é só sobre reis e batalhas — também é sobre pessoas comuns vivendo vidas comuns."))
        ),
        listOf("A erupção de 79 d.C. preservou a cidade.", "Objetos do cotidiano revelam a vida romana.", "História também vive nos detalhes comuns.")),

    Article(6, "Por que o oceano é tão pouco explorado?", "Oceanos", 4, "🐋",
        "Conhecemos melhor a superfície da Lua do que o fundo do nosso próprio planeta.",
        listOf(
            ArticleSection("Um lugar hostil para humanos", listOf(
                "A pressão no fundo do mar pode esmagar equipamentos. A luz do Sol não chega lá, e as temperaturas são baixas.",
                "Explorar exige submarinos resistentes, robôs e muita energia — tudo isso custa caro.")),
            ArticleSection("Mesmo assim, vale a pena", listOf(
                "O oceano regula o clima, produz oxigênio e abriga formas de vida que nem imaginamos.",
                "Cada expedição encontra espécies novas. O fundo do mar pode guardar respostas sobre a origem da vida e sobre o futuro do planeta."))
        ),
        listOf("A pressão e a escuridão dificultam a exploração.", "Grande parte do oceano segue desconhecida.", "Explorar o mar ajuda a entender o clima e a vida."),
        premium = true),

    Article(7, "O truque mental que faz você comprar coisas", "Mundo", 4, "🏷️",
        "Preços, cores e palavras são desenhados para influenciar suas decisões sem você perceber.",
        listOf(
            ArticleSection("Seu cérebro adora atalhos", listOf(
                "Para decidir rápido, a mente usa atalhos. Um preço terminando em ,99 parece bem menor que o número seguinte, mesmo sendo quase igual.",
                "Ofertas com limite de tempo criam urgência e empurram decisões impulsivas.")),
            ArticleSection("Como se proteger", listOf(
                "Reconhecer esses padrões já reduz o efeito deles. Perguntar 'eu queria isso antes de ver a oferta?' é um bom teste.",
                "Curiosidade também é defesa: entender como a mente funciona te dá mais controle sobre ela."))
        ),
        listOf("Preços e ofertas exploram atalhos mentais.", "Urgência artificial aumenta impulso.", "Perceber o truque ajuda a decidir melhor."),
        premium = true),

    Article(8, "As árvores conversam entre si por baixo da terra", "Natureza", 5, "🌳",
        "Florestas não são só um monte de árvores juntas. Existe uma rede viva conectando tudo.",
        listOf(
            ArticleSection("A internet das árvores", listOf(
                "Fungos no solo conectam raízes de árvores diferentes, formando redes que trocam nutrientes e sinais químicos.",
                "Por essa rede, uma árvore pode enviar açúcares para outra que está com pouca luz ou em dificuldade.")),
            ArticleSection("Uma floresta cooperativa", listOf(
                "Quando uma planta sofre ataque de insetos, pode liberar sinais que deixam vizinhas em alerta.",
                "A floresta funciona mais como comunidade do que como competição isolada — embora os cientistas ainda debatam os limites dessa cooperação."))
        ),
        listOf("Fungos conectam raízes em redes subterrâneas.", "Árvores podem trocar nutrientes e sinais.", "Florestas funcionam como sistemas conectados.")),

    Article(9, "Por que o mar é salgado?", "Oceanos", 4, "🧂",
        "A chuva que cai no oceano é doce. Então de onde vem todo esse sal?",
        listOf(
            ArticleSection("A chuva não é salgada", listOf(
                "A água dos rios também é doce, mas carrega pequenas quantidades de sais minerais arrancados das rochas. Ao longo de milhões de anos, esses sais chegam ao mar.",
                "O Sol evapora a água, mas deixa os sais para trás. Como a evaporação continua e a água volta como chuva, a concentração de sal aumenta aos poucos.")),
            ArticleSection("Um equilíbrio antigo", listOf(
                "O oceano não fica cada vez mais salgado para sempre: parte dos sais é removida por processos geológicos, organismos e depósitos no fundo do mar.",
                "A salinidade varia entre regiões. Mares fechados e quentes, com muita evaporação e pouca entrada de água doce, tendem a ser mais salgados."))
        ),
        listOf("Rios levam sais das rochas para o mar.", "A evaporação concentra os sais.", "A salinidade varia conforme clima e geografia."),
        sources = listOf("NOAA — Why is the ocean salty?", "USGS — Salinity of ocean water")),

    Article(10, "Como o GPS sabe exatamente onde você está?", "Tecnologia", 5, "🛰️",
        "Seu celular conversa com satélites a milhares de quilômetros e calcula sua posição em segundos.",
        listOf(
            ArticleSection("Relógios no espaço", listOf(
                "O GPS é uma constelação de satélites que transmitem continuamente a hora exata e a posição de sua órbita. O receptor no seu celular compara os horários de chegada dos sinais.",
                "A diferença de tempo vira distância. Com sinais de pelo menos quatro satélites, o aparelho resolve sua posição em três dimensões.")),
            ArticleSection("Por que às vezes erra?", listOf(
                "Prédios, montanhas, vidros e interferências atrasam os sinais. Em ambientes fechados ou em cânions urbanos, o erro pode aumentar bastante.",
                "Sistemas de augmentação, como o SBAS, e combinações com outros sistemas de navegação ajudam a melhorar a precisão em celulares modernos."))
        ),
        listOf("Satélites enviam hora e posição.", "O atraso do sinal é convertido em distância.", "Quatro satélites permitem calcular a posição."),
        sources = listOf("GPS.gov", "NASA — How GPS works"),
        premium = true),

    Article(11, "Por que bocejamos?", "Corpo humano", 4, "🥱",
        "O bocejo é um dos comportamentos mais universais — e ainda não tem uma explicação única.",
        listOf(
            ArticleSection("Nem só de sono", listOf(
                "Bocejamos quando estamos cansados, mas também ao acordar, em momentos de tédio ou até antes de uma atividade importante.",
                "O bocejo envolve abrir a boca, inspirar profundamente e alongar músculos da face. Ele aparece em muitas espécies de mamíferos e até em algumas aves.")),
            ArticleSection("Contágio e termostato", listOf(
                "Ver, ouvir ou até pensar em alguém bocejando aumenta a chance de bocejar. Esse contágio é mais forte entre pessoas próximas e sugere um papel social.",
                "Uma hipótese popular diz que o bocejo ajuda a regular a temperatura do cérebro, mas os cientistas ainda debatem o quanto isso explica o comportamento."))
        ),
        listOf("Bocejar não é só sinal de sono.", "O bocejo é contagioso socialmente.", "A função exata ainda é estudada."),
        sources = listOf("NIH — Why do we yawn?", "American Psychological Association")),

    Article(12, "A biblioteca escondida no deserto que guarda manuscritos raros", "História", 5, "📜",
        "Em Chinguetti, no deserto da Mauritânia, famílias preservam bibliotecas com séculos de história.",
        listOf(
            ArticleSection("Uma cidade de estudiosos", listOf(
                "Chinguetti foi um importante centro de comércio e de peregrinação no Saara. Suas bibliotecas reúnem manuscritos sobre religião, direito, astronomia, matemática e poesia.",
                "Muitos acervos pertencem a famílias que os transmitem de geração em geração. As condições secas do deserto ajudaram a conservar o papel.")),
            ArticleSection("Preservar é um desafio", listOf(
                "Areia, umidade, insetos e o clima extremo ameaçam os manuscritos. Projetos de digitalização e restauração tentam proteger o conteúdo para o futuro.",
                "As bibliotecas também contam uma história mais ampla: o continente africano sempre teve centros de conhecimento e redes de comércio intelectual."))
        ),
        listOf("Chinguetti foi um centro de saber no Saara.", "Famílias mantêm bibliotecas de manuscritos.", "Digitalização ajuda a preservar o acervo."),
        sources = listOf("UNESCO — Chinguetti", "Smithsonian Magazine"),
        premium = true),

    Article(13, "O que existe no centro da Via Láctea?", "Espaço", 5, "🌌",
        "No coração da nossa galáxia há um objeto tão compacto que sua gravidade domina tudo ao redor.",
        listOf(
            ArticleSection("Sagitário A*", listOf(
                "Observações de estrelas orbitando o centro da Via Láctea indicam a presença de um buraco negro supermassivo, chamado Sagitário A*.",
                "Ele tem milhões de vezes a massa do Sol, mas ocupa uma região relativamente pequena. A matéria ao redor brilha em rádio, raios X e outras faixas.")),
            ArticleSection("Como sabemos?", listOf(
                "Astrônomos acompanham estrelas muito próximas ao centro galáctico. Suas órbitas rápidas só podem ser explicadas por uma massa enorme e invisível.",
                "O Telescópio Event Horizon colaborou com uma imagem da sombra do buraco negro em 2022, reforçando o que as órbitas já sugeriam."))
        ),
        listOf("Sagitário A* é um buraco negro supermassivo.", "Estrelas próximas revelam sua massa.", "A imagem de 2022 confirmou previsões."),
        sources = listOf("NASA — Sagittarius A*", "ESO — Galactic Centre"),
        premium = true),

    Article(14, "Por que algumas pessoas têm medo de palhaços?", "Mente", 4, "🤡",
        "A coulrofobia pode parecer curiosa, mas o medo de palhaços tem explicações psicológicas bastante concretas.",
        listOf(
            ArticleSection("Um rosto ambíguo", listOf(
                "A maquiagem de palhaço esconde expressões faciais que usamos para interpretar intenções. O cérebro pode interpretar um rosto difícil de ler como imprevisível.",
                "O contraste entre cores alegres e um olhar fixo cria uma sensação de estranheza. Isso é diferente de uma fobia clínica, que causa sofrimento intenso.")),
            ArticleSection("Memórias e cultura", listOf(
                "Experiências assustadoras na infância, filmes e histórias de terror podem reforçar a associação entre palhaços e perigo.",
                "Fobias específicas são tratadas com abordagens como terapia de exposição, sempre com acompanhamento profissional."))
        ),
        listOf("Rostos ambíguos podem gerar desconfiança.", "Cultura e memórias influenciam o medo.", "Fobia clínica tem tratamento."),
        sources = listOf("American Psychological Association", "Smithsonian Magazine"),
        premium = true),

    Article(15, "As abelhas dançam para conversar", "Natureza", 4, "🐝",
        "Quando encontra comida, uma abelha pode voltar para a colmeia e contar às outras usando uma dança.",
        listOf(
            ArticleSection("A dança do requebrado", listOf(
                "A abelha dança em forma de oito. A direção do trecho reto em relação ao Sol indica o caminho, e a duração da vibração comunica a distância.",
                "As companheiras acompanham a dança de perto e depois saem para procurar o local indicado. É uma forma de comunicação simbólica sofisticada.")),
            ArticleSection("Um mapa vivo", listOf(
                "A dança funciona melhor em colmeias escuras, onde o tato e a vibração são mais importantes que a visão.",
                "Cientistas continuam estudando como as abelhas ajustam a mensagem quando o ambiente muda e como o cérebro tão pequeno processa tanta informação."))
        ),
        listOf("A dança indica direção e distância.", "As abelhas usam o Sol como referência.", "A comunicação ajuda a colmeia a encontrar alimento."),
        sources = listOf("Scientific American", "Nature — Honeybee communication")),

    Article(16, "A cidade que tirou os carros do centro", "Mundo", 5, "🚶",
        "Pontevedra, na Espanha, transformou ruas dominadas por carros em um centro pensado para pedestres.",
        listOf(
            ArticleSection("Uma mudança radical", listOf(
                "A partir dos anos 1990, a cidade reduziu o tráfego no centro, limitou a velocidade e ampliou calçadas e espaços públicos.",
                "O objetivo era recuperar a qualidade de vida, a segurança e o comércio local. Hoje, grande parte do centro é percorrida a pé.")),
            ArticleSection("O que mudou", listOf(
                "Estudos e relatos apontam aumento da circulação de pessoas, mais atividade no comércio e redução de acidentes. Também houve críticas e adaptações ao longo do processo.",
                "O caso de Pontevedra é usado como exemplo em debates sobre mobilidade, mas cada cidade precisa considerar seu tamanho, transporte público e contexto."))
        ),
        listOf("Pontevedra reduziu o tráfego no centro.", "Calçadas e espaços públicos ganharam espaço.", "O modelo precisa ser adaptado a cada cidade."),
        sources = listOf("BBC Travel", "The Guardian — Pontevedra")),

// ===== ARTES =====
Article(17, "Por que a Mona Lisa é tão famosa?", "Artes", 5, "🖼️", "O quadro mais famoso do mundo guarda um sorriso que intriga há séculos.",
  listOf(
    ArticleSection("A obra e seu autor", listOf("A Mona Lisa foi pintada por Leonardo da Vinci no início do século XVI, na Itália renascentista. Acredita-se que a modelo tenha sido Lisa Gherardini, esposa de um comerciante de Florença. Leonardo carregou o quadro consigo por anos e continuou retocando-o até o fim da vida.", "A obra é pequena para a sua fama, com menos de um metro de altura. Ela foi pintada em madeira, e não em tela, como muitos imaginam. Hoje ela fica exposta no Museu do Louvre, em Paris, protegida por vidro e sempre cercada por multidões.")),
    ArticleSection("O sorriso e a técnica", listOf("O sorriso da Mona Lisa parece mudar conforme o ângulo de quem olha, ora discreto, ora mais evidente. Esse efeito vem da técnica do sfumato, criada por Leonardo, que suaviza os contornos e mistura as cores sem linhas marcadas. O resultado é um rosto com uma expressão difícil de definir, entre a serenidade e a ironia.", "O olhar da personagem também parece acompanhar o visitante pela sala. Esse truque acontece porque os olhos foram pintados de frente, olhando diretamente para quem observa. A combinação de técnica e mistério transformou um retrato comum em um enigma visual.")),
    ArticleSection("O roubo que criou a lenda", listOf("Durante séculos, a Mona Lisa era uma obra respeitada, mas não era a celebridade que é hoje. Tudo mudou em 1911, quando o quadro foi roubado do Louvre por um funcionário do museu. O caso virou notícia no mundo inteiro e o espaço vazio na parede atraiu ainda mais visitantes curiosos.", "A obra só foi recuperada alguns anos depois, na Itália, e devolvida à França. O episódio transformou a Mona Lisa em um símbolo da arte e da cultura popular. Desde então, ela aparece em livros, filmes, camisetas e paródias, e sua fama só continua crescendo.")),
    ArticleSection("Por que ela continua fascinando?", listOf("Parte do fascínio vem das perguntas sem resposta sobre a obra. Quem era exatamente a modelo, por que Leonardo nunca entregou o retrato e o que o sorriso realmente esconde são mistérios que nunca foram totalmente resolvidos. Cada geração reinterpreta o quadro à sua maneira.", "A Mona Lisa também representa o ideal do Renascimento, com equilíbrio, realismo e atenção aos detalhes da natureza humana. Ela é ao mesmo tempo uma obra de arte, um ícone da cultura e um fenômeno de mídia. É essa mistura que mantém milhões de pessoas viajando para vê-la todos os anos."))
  ),
  listOf("A Mona Lisa foi pintada por Leonardo da Vinci no início do século XVI.", "Sua fama cresceu muito depois do roubo do quadro em 1911.", "O sorriso enigmático é resultado da técnica do sfumato."),
  sources = listOf("Encyclopaedia Britannica", "Museu do Louvre"),
  funFact = "Antes do roubo de 1911, a Mona Lisa era bem menos conhecida do que outras obras do Louvre, como a Vênus de Milo.",
  visualCaption = "Retrato de mulher com sorriso enigmático, de vestido escuro e véu, diante de uma paisagem com montanhas e rio ao fundo.",
  premium = false),

Article(18, "Como nasceu o grafite?", "Artes", 4, "🎨", "Do muro da rua à galeria de arte, o grafite transformou a cidade em tela.",
  listOf(
    ArticleSection("As primeiras assinaturas nas ruas", listOf("O grafite moderno nasceu nas grandes cidades dos Estados Unidos, no final dos anos 1960 e ao longo dos anos 1970. Jovens começaram a escrever seus apelidos, chamados de tags, em muros, trens e estações de metrô. A ideia era simples: deixar uma marca e ser visto pela cidade inteira.", "No início, muita gente via essas assinaturas apenas como vandalismo. Para os jovens que as faziam, porém, era uma forma de identidade e de pertencimento. Cada tag tinha um estilo próprio, com letras alongadas, cores fortes e traços impossíveis de confundir.")),
    ArticleSection("A cultura hip-hop e a explosão do grafite", listOf("Nos anos 1970, o grafite se uniu à cultura hip-hop que nascia no bairro do Bronx, em Nova York. A música, a dança e a arte de rua cresceram juntas como formas de expressão de jovens das periferias. O grafite passou a ocupar trens inteiros, com painéis coloridos e letras cada vez mais elaboradas.", "Artistas começaram a criar personagens, cenários e mensagens sociais em suas obras. O grafite deixou de ser só uma assinatura e virou uma linguagem visual completa. Galerias e museus passaram a notar esses artistas, e alguns deles foram convidados a expor seus trabalhos.")),
    ArticleSection("Do vandalismo à arte reconhecida", listOf("Com o passar das décadas, o grafite foi ganhando espaço em murais autorizados, festivais de arte urbana e projetos de revitalização de bairros. Cidades do mundo inteiro passaram a encomendar painéis para embelezar espaços públicos. No Brasil, o grafite se tornou parte forte da identidade visual de cidades como São Paulo.", "Artistas como o britânico Banksy ajudaram a levar o grafite para as manchetes e para os leilões de arte. Ao mesmo tempo, o debate continua: quando é arte e quando é pichação depende do contexto, da autorização e da intenção. Essa fronteira faz parte da própria história do grafite.")),
    ArticleSection("O grafite hoje", listOf("Hoje o grafite convive com outras linguagens, como o muralismo, o lambe-lambe e a arte digital. Muitos grafiteiros trabalham com marcas, prefeituras e projetos sociais, levando cor a escolas, hospitais e comunidades. A rua continua sendo a principal galeria, aberta a todos e sem ingresso.", "A força do grafite está na sua capacidade de falar da cidade e para a cidade. Ele registra protestos, celebra culturas locais e transforma muros esquecidos em pontos de encontro. É uma arte que nasce do povo e volta para o povo."))
  ),
  listOf("O grafite moderno surgiu com as tags em Nova York no final dos anos 1960.", "Ele cresceu junto com a cultura hip-hop no Bronx, nos anos 1970.", "Hoje o grafite é reconhecido como arte urbana em murais e galerias."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "Nos anos 1970, trens inteiros do metrô de Nova York circulavam cobertos de grafite, transformando o transporte público em galeria móvel.",
  visualCaption = "Muro de tijolos coberto por grafite colorido, com letras estilizadas e um personagem sorrindo.",
  premium = false),

Article(19, "O que é arte abstrata?", "Artes", 4, "🔷", "Sem retratar nada reconhecível, a arte abstrata fala direto com as emoções.",
  listOf(
    ArticleSection("Uma arte sem figuras", listOf("A arte abstrata é aquela que não tenta representar pessoas, paisagens ou objetos do mundo real. Em vez disso, ela usa cores, formas, linhas e texturas como linguagem principal. Um quadro abstrato pode ser feito só de quadrados coloridos ou de manchas que parecem não ter ordem.", "Isso não significa que a obra não tenha sentido. O sentido está na sensação que ela provoca, na harmonia das cores e no movimento das formas. Cada pessoa pode interpretar a mesma obra de um jeito diferente, e isso faz parte da proposta.")),
    ArticleSection("O nascimento no início do século XX", listOf("A arte abstrata surgiu no início do século XX, em um período de grandes mudanças na ciência, na tecnologia e na sociedade. Artistas como Wassily Kandinsky começaram a pintar obras sem nenhuma figura reconhecível, inspirados pela música e pelas emoções. Para Kandinsky, as cores funcionavam como notas musicais.", "Outro nome importante foi Piet Mondrian, famoso por seus quadros de linhas pretas e retângulos em vermelho, azul e amarelo. Ele buscava uma arte pura, equilibrada e universal. Com o tempo, o abstracionismo se espalhou pela Europa e pelas Américas, influenciando a pintura, a escultura e até a arquitetura.")),
    ArticleSection("Como olhar para uma obra abstrata?", listOf("Muita gente olha para um quadro abstrato e pensa que qualquer pessoa poderia fazê-lo. Mas por trás das formas aparentemente simples há estudo de composição, equilíbrio e cor. O artista escolhe cada elemento para criar tensão, calma, ritmo ou contraste.", "Uma boa forma de apreciar a arte abstrata é observar sem procurar um objeto escondido. Pergunte-se o que as cores transmitem, se a obra parece agitada ou tranquila e o que ela faz você sentir. A experiência é mais parecida com ouvir uma música sem letra do que com ler uma história.")),
    ArticleSection("A influência da arte abstrata", listOf("A arte abstrata mudou para sempre a maneira de pensar a pintura. Depois dela, ficou claro que a arte não precisa copiar a realidade para ser arte. Ela pode ser pura expressão, experimentação e liberdade.", "Sua influência aparece até hoje no design, na moda, na publicidade e na decoração. Cores fortes, formas geométricas e composições ousadas nasceram, em grande parte, dessa revolução. A arte abstrata provou que o invisível também pode ser representado."))
  ),
  listOf("A arte abstrata não representa objetos reconhecíveis do mundo real.", "Ela surgiu no início do século XX, com artistas como Kandinsky e Mondrian.", "O sentido da obra está nas cores, formas e emoções que ela provoca."),
  sources = listOf("Encyclopaedia Britannica", "Museu de Arte Moderna de Nova York"),
  funFact = "Kandinsky dizia que ouvia cores como se fossem sons, e associava o amarelo ao som de um trompete.",
  visualCaption = "Tela com formas geométricas coloridas — quadrados, círculos e linhas — sem nenhuma figura reconhecível.",
  premium = false),

// ===== ESPORTES =====
Article(20, "Como surgiu a Copa do Mundo?", "Esportes", 5, "⚽", "O maior torneio de futebol do planeta nasceu de um sonho de unir países pelo esporte.",
  listOf(
    ArticleSection("O futebol antes da Copa", listOf("No início do século XX, o futebol já era jogado em muitos países, mas não existia um torneio mundial de seleções. Os Jogos Olímpicos tinham futebol, mas só aceitavam jogadores amadores. Os profissionais, que já existiam em vários países, ficavam de fora.", "A FIFA, entidade que organiza o futebol mundial, começou a discutir a criação de um campeonato próprio. A ideia era reunir as melhores seleções do mundo em um único torneio. O projeto ganhou força com o dirigente francês Jules Rimet, presidente da FIFA na época.")),
    ArticleSection("A primeira Copa, em 1930", listOf("A primeira Copa do Mundo aconteceu em 1930, no Uruguai, país que havia vencido o futebol olímpico nas edições anteriores. Treze seleções participaram do torneio, a maioria das Américas, pois a viagem de navio da Europa era longa e cara. A final foi disputada entre Uruguai e Argentina, com vitória dos donos da casa.", "O troféu original levava o nome de Jules Rimet, em homenagem ao idealizador do torneio. A taça seria entregue em definitivo à primeira seleção que vencesse três vezes. O Brasil conquistou esse direito em 1970, após vencer sua terceira Copa.")),
    ArticleSection("A Copa vira um fenômeno mundial", listOf("Com o passar das décadas, a Copa do Mundo cresceu e se tornou o evento esportivo mais assistido do planeta. O torneio passou a ser disputado a cada quatro anos, com eliminatórias em todos os continentes. Milhões de pessoas acompanham os jogos, e a final é vista por bilhões de espectadores ao redor do mundo.", "A Copa também se tornou um palco de histórias inesquecíveis, como grandes viradas, gols históricos e seleções surpreendentes. Cada edição deixa uma marca no país anfitrião, com novos estádios, festas nas ruas e torcedores de todas as nacionalidades. O futebol, por um mês, vira uma língua comum.")),
    ArticleSection("O Brasil e a Copa", listOf("O Brasil é o único país que participou de todas as edições da Copa do Mundo. A seleção brasileira é também a maior vencedora, com cinco títulos conquistados ao longo das décadas. Essa história ajudou a construir a imagem do Brasil como o país do futebol.", "A relação do Brasil com a Copa vai além dos títulos. Craques como Pelé, considerado um dos maiores jogadores de todos os tempos, brilharam justamente nesse torneio. A camisa amarela se tornou um dos símbolos mais reconhecidos do esporte mundial."))
  ),
  listOf("A primeira Copa do Mundo foi disputada em 1930, no Uruguai.", "O torneio foi idealizado por Jules Rimet, presidente da FIFA.", "O Brasil é o único país presente em todas as edições e o maior vencedor."),
  sources = listOf("FIFA", "Encyclopaedia Britannica"),
  funFact = "A taça original da Copa, o troféu Jules Rimet, foi roubada no Brasil em 1983 e nunca foi recuperada.",
  visualCaption = "Estádio lotado em dia de final, com bandeiras de vários países e a taça dourada no centro do gramado.",
  premium = false),

Article(21, "Por que o futebol tem 11 jogadores?", "Esportes", 4, "🥅", "O número mais famoso do esporte não foi sorte: foi uma escolha que equilibrou o jogo.",
  listOf(
    ArticleSection("As primeiras regras do futebol", listOf("O futebol moderno começou a ganhar regras na Inglaterra, no século XIX. Antes disso, cada escola e cada cidade jogava com suas próprias normas, e o número de jogadores variava muito. Algumas partidas reuniam dezenas de pessoas de cada lado, quase sem organização.", "Em 1863, foi criada a Football Association, que unificou as regras do esporte. Aos poucos, o futebol passou a ter um formato padrão, com campo delimitado, traves, goleiro e tempos definidos. O número de jogadores também foi se consolidando nesse processo.")),
    ArticleSection("Por que 11 e não 10 ou 12?", listOf("Não existe um único documento explicando por que o número escolhido foi 11. Historiadores acreditam que o formato foi se consolidando por costume e equilíbrio. Onze jogadores permitem dividir o time em defesa, meio-campo e ataque, sem deixar o campo vazio nem lotado demais.", "Com menos jogadores, o campo ficaria grande demais e o jogo perderia disputas e intensidade. Com mais jogadores, haveria aglomeração, pouco espaço e menos chances de jogadas criativas. O número 11 acabou sendo o meio-termo ideal para o tamanho do campo e o ritmo do jogo.")),
    ArticleSection("As posições e a tática", listOf("Com 11 jogadores, os técnicos podem montar formações variadas, como times mais defensivos ou mais ofensivos. As posições clássicas são goleiro, defensores, meio-campistas e atacantes. Cada jogador tem uma função, mas o futebol moderno pede que todos participem do ataque e da defesa.", "Ao longo da história, as formações mudaram muito, do antigo esquema com muitos atacantes até os sistemas atuais, mais equilibrados. Mas o número de jogadores nunca mudou. Isso mostra como o formato de 11 se tornou parte da identidade do esporte.")),
    ArticleSection("E em outros esportes?", listOf("Outros esportes de equipe têm números diferentes por causa do tamanho da quadra ou do campo e do ritmo do jogo. O basquete, por exemplo, tem 5 jogadores por time, e o vôlei, 6. Cada esporte encontrou o número que melhor equilibra espaço, velocidade e estratégia.", "No futebol, o 11 virou também um símbolo cultural. Fala-se em time titular, em os 11 em campo e em escalações que todo torcedor decora. É um número que resume a tradição de mais de um século e meio de futebol."))
  ),
  listOf("O futebol moderno foi organizado na Inglaterra, no século XIX.", "O número 11 equilibra defesa, meio-campo e ataque no tamanho do campo.", "As formações mudaram ao longo do tempo, mas o número de jogadores não."),
  sources = listOf("Encyclopaedia Britannica", "FIFA"),
  funFact = "Nas primeiras partidas de futebol na Inglaterra, alguns jogos tinham mais de 20 jogadores de cada lado, sem posições fixas.",
  visualCaption = "Campo de futebol visto de cima, com 11 jogadores de cada time distribuídos em defesa, meio-campo e ataque.",
  premium = false),

Article(22, "A origem das Olimpíadas", "Esportes", 5, "🏅", "De uma festa religiosa na Grécia Antiga ao maior evento esportivo do mundo.",
  listOf(
    ArticleSection("Os jogos da Grécia Antiga", listOf("As Olimpíadas nasceram na Grécia Antiga, na cidade de Olímpia, há mais de dois mil e setecentos anos. Segundo a tradição, os primeiros jogos aconteceram no século VIII a.C., como parte de uma festa em homenagem ao deus Zeus. Os atletas competiam em corridas, lutas, lançamento de disco e outras provas.", "Na época, os jogos eram muito mais do que esporte. Eles reuniam cidades gregas que viviam em guerra, e durante o evento era declarada uma trégua sagrada. Os vencedores recebiam uma coroa de folhas de oliveira e se tornavam heróis em suas cidades.")),
    ArticleSection("O fim dos jogos antigos", listOf("Os jogos de Olímpia duraram por mais de mil anos, com edições regulares a cada quatro anos. Com o tempo, porém, a Grécia foi dominada pelo Império Romano e os jogos foram perdendo sua força religiosa. No final do século IV, eles foram proibidos, e a tradição ficou esquecida por séculos.", "As ruínas de Olímpia permaneceram enterradas até serem redescobertas por arqueólogos no século XIX. Foi nesse contexto de redescoberta do mundo antigo que surgiu a ideia de trazer os jogos de volta. A Grécia Antiga voltava a inspirar o mundo moderno.")),
    ArticleSection("O renascimento moderno", listOf("O renascimento das Olimpíadas foi liderado pelo educador francês Pierre de Coubertin, no final do século XIX. Ele acreditava que o esporte podia promover a paz, a educação e a amizade entre os povos. Em 1896, Atenas recebeu os primeiros Jogos Olímpicos da era moderna, com atletas de pouco mais de uma dezena de países.", "As primeiras edições eram bem menores que as atuais, com poucas modalidades e quase nenhum público internacional. Mesmo assim, o ideal olímpico foi ganhando força. A cada edição, mais países e mais esportes se juntavam à festa.")),
    ArticleSection("As Olimpíadas hoje", listOf("Hoje as Olimpíadas reúnem milhares de atletas de praticamente todos os países do mundo. O evento inclui dezenas de modalidades, do atletismo à ginástica, do futebol ao surfe. A chama olímpica, acesa na Grécia, viaja até a cidade-sede e simboliza a ligação entre os jogos antigos e os modernos.", "Os anéis olímpicos, criados no início do século XX, representam a união dos continentes. As cores foram escolhidas porque, combinadas, aparecem nas bandeiras de todos os países. Mais de um século depois de seu renascimento, as Olimpíadas continuam sendo o maior palco do esporte mundial."))
  ),
  listOf("As Olimpíadas antigas nasceram em Olímpia, na Grécia, há mais de 2.700 anos.", "Os jogos modernos foram recriados em 1896, em Atenas, por Pierre de Coubertin.", "Os anéis olímpicos simbolizam a união dos povos pelo esporte."),
  sources = listOf("Comitê Olímpico Internacional", "Encyclopaedia Britannica"),
  funFact = "Nas Olimpíadas da Grécia Antiga, os atletas competiam nus, e as mulheres não podiam participar nem assistir às provas.",
  visualCaption = "Tocha olímpica acesa e os cinco anéis coloridos sobre o estádio, com corredores ao fundo.",
  premium = false),

// ===== HISTÓRIAS E LENDAS =====
Article(23, "A lenda do Saci", "Histórias e Lendas", 4, "🌪️", "Um menino de uma perna só, gorro vermelho e travessuras que atravessam gerações.",
  listOf(
    ArticleSection("Quem é o Saci?", listOf("O Saci é um dos personagens mais conhecidos do folclore brasileiro. Ele é descrito como um menino negro, de uma perna só, que usa um gorro vermelho e fuma um cachimbo. O Saci vive nas matas e aparece no meio de redemoinhos de vento, assobiando e sumindo antes que alguém consiga pegá-lo.", "Ele é famoso por suas travessuras: esconde objetos, faz barulhos estranhos, assusta animais e confunde quem passa pela floresta. Ao mesmo tempo, o Saci é visto como protetor da mata, pois castiga quem desrespeita a natureza. Ele é travesso, mas não é considerado um vilão.")),
    ArticleSection("As origens da lenda", listOf("A lenda do Saci nasceu da mistura das culturas que formaram o Brasil. Histórias de seres das matas já existiam entre os povos indígenas, e foram se misturando com crenças trazidas pelos africanos escravizados e pelos colonizadores europeus. O resultado foi um personagem único, que carrega elementos de várias tradições.", "O gorro vermelho, por exemplo, lembra figuras do folclore europeu, enquanto a ligação com a mata e os ventos tem raízes indígenas e africanas. O Saci é, nesse sentido, um retrato da própria formação cultural brasileira. Ele muda um pouco de região para região, mas sua essência permanece a mesma.")),
    ArticleSection("O Saci na cultura brasileira", listOf("O Saci ficou ainda mais famoso com a obra de Monteiro Lobato, que o transformou em personagem do Sítio do Picapau Amarelo. Nos livros e na televisão, o Saci aparece como amigo de Pedrinho e Narizinho, sempre aprontando e contando histórias. Essa versão ajudou a apresentar a lenda para gerações de crianças.", "Hoje o Saci é celebrado em festas, escolas, livros e desenhos animados. Existe até uma data em sua homenagem, comemorada no dia 31 de outubro, como alternativa brasileira ao Halloween. A ideia é valorizar o folclore nacional e lembrar que o Brasil tem suas próprias criaturas mágicas.")),
    ArticleSection("Por que o Saci continua vivo?", listOf("O Saci continua vivo porque sua história é contada de boca em boca, de avós para netos, de professores para alunos. Ele representa a imaginação, a esperteza e a relação do povo brasileiro com a natureza. Cada contador acrescenta um detalhe novo, e a lenda nunca fica igual.", "Além disso, o Saci é um símbolo de resistência cultural. Ele sobreviveu a séculos de mudanças e continua aparecendo sempre que alguém fala de folclore no Brasil. Enquanto houver mata, vento e histórias para contar, haverá um Saci por perto."))
  ),
  listOf("O Saci é um menino de uma perna só, com gorro vermelho e cachimbo.", "Sua lenda mistura influências indígenas, africanas e europeias.", "Monteiro Lobato ajudou a popularizar o Saci no Sítio do Picapau Amarelo."),
  sources = listOf("Encyclopaedia Britannica", "Instituto do Patrimônio Histórico e Artístico Nacional"),
  funFact = "Diz a lenda que é possível capturar o Saci jogando uma peneira sobre o redemoinho onde ele se esconde, e que quem tira seu gorro ganha um desejo.",
  visualCaption = "Menino de uma perna só, gorro vermelho e cachimbo, girando dentro de um redemoinho na mata.",
  premium = false),

Article(24, "O mito de Atlântida", "Histórias e Lendas", 5, "🌊", "Uma ilha fabulosa que afundou no mar e nunca mais foi encontrada.",
  listOf(
    ArticleSection("A história contada por Platão", listOf("Atlântida foi descrita pela primeira vez pelo filósofo grego Platão, no século IV a.C. Em dois de seus textos, ele conta que existia uma grande ilha além das Colunas de Hércules, no oceano Atlântico. A ilha seria o centro de um império poderoso, rico e avançado, que acabou afundando no mar em um único dia e uma única noite.", "Segundo Platão, os atlantes se tornaram arrogantes e gananciosos, e foram punidos pelos deuses com terremotos e enchentes. A história era, para ele, uma espécie de lição moral sobre o perigo do orgulho e da ambição. Não está claro se Platão acreditava que Atlântida existiu de verdade ou se a inventou como alegoria.")),
    ArticleSection("A busca por Atlântida", listOf("Ao longo dos séculos, exploradores, historiadores e sonhadores tentaram localizar Atlântida. Alguns procuraram no Mediterrâneo, outros no oceano Atlântico, no Caribe e até na Antártida. Cada nova descoberta arqueológica ou geológica alimentava teorias sobre onde a ilha perdida poderia estar.", "Uma das hipóteses mais discutidas associa Atlântida à ilha de Santorini, na Grécia, destruída por uma erupção vulcânica há milhares de anos. Outra teoria aponta para a cidade de Tartessos, na antiga Península Ibérica. Nenhuma delas foi comprovada, e a maioria dos estudiosos considera Atlântida um mito, não um fato histórico.")),
    ArticleSection("Por que o mito sobrevive?", listOf("Atlântida sobrevive porque mistura mistério, aventura e a ideia de uma civilização perdida. A imagem de uma cidade avançada engolida pelo mar fascina gerações e inspirou livros, filmes e jogos. É um mito que fala do medo de perder tudo de repente e da nostalgia por um passado idealizado.", "O mito também se adapta a cada época. Em alguns momentos, Atlântida foi vista como uma utopia; em outros, como um aviso sobre o colapso de impérios. Cada geração reconta a história com seus próprios medos e esperanças.")),
    ArticleSection("Atlântida na cultura popular", listOf("Hoje Atlântida aparece em animações, quadrinhos, videogames e romances de fantasia. Ela virou sinônimo de lugar perdido e maravilhoso, que talvez ainda exista em algum lugar do oceano. Para muitos, a busca por Atlântida é menos sobre encontrar uma ilha e mais sobre o prazer de imaginar.", "Mesmo sem provas de sua existência, Atlântida continua sendo um dos mitos mais famosos do mundo. Ela mostra como uma história contada há mais de dois mil anos pode continuar viva, atravessando culturas e gerações."))
  ),
  listOf("Atlântida foi descrita por Platão no século IV a.C., como uma ilha que afundou no mar.", "Não há provas de que Atlântida tenha existido de verdade.", "O mito inspirou buscas, teorias e inúmeras obras de ficção."),
  sources = listOf("Encyclopaedia Britannica", "National Geographic"),
  funFact = "O nome do oceano Atlântico pode ter relação com Atlântida, já que Platão situou a ilha além das Colunas de Hércules, no Atlântico.",
  visualCaption = "Cidade antiga com templos e colunas afundando nas águas do mar, cercada por ondas e peixes.",
  premium = false),

Article(25, "A história do Papai Noel", "Histórias e Lendas", 4, "🎅", "De um santo generoso do século IV ao velhinho de roupa vermelha que visita milhões de casas.",
  listOf(
    ArticleSection("São Nicolau, o santo generoso", listOf("A história do Papai Noel começa com São Nicolau, um bispo que viveu no século IV, na região que hoje é a Turquia. Ele era conhecido por sua generosidade e por ajudar os pobres em segredo, deixando moedas e presentes para quem precisava. Com o tempo, Nicolau se tornou o santo protetor das crianças.", "A devoção a São Nicolau se espalhou pela Europa e chegou aos Países Baixos, onde ele era chamado de Sinterklaas. Os colonizadores holandeses levaram a tradição para a América do Norte, e o nome foi se transformando até virar Santa Claus em inglês, e Papai Noel em português.")),
    ArticleSection("O poema que criou a imagem", listOf("A imagem moderna do Papai Noel ganhou forma no século XIX. Em 1823, foi publicado um poema que descrevia um velhinho alegre, de barba branca, que chegava em um trenó puxado por renas na noite de Natal. O poema ajudou a fixar detalhes que usamos até hoje, como a entrada pela chaminé e as meias penduradas na lareira.", "Ao longo do século XIX, ilustradores começaram a desenhar o Papai Noel com roupa vermelha, botas pretas e saco de presentes. A figura foi se padronizando e se espalhando por livros, cartões e vitrines de lojas. O Papai Noel deixava de ser apenas um santo e virava um personagem querido do Natal.")),
    ArticleSection("A roupa vermelha e a fama mundial", listOf("No século XX, campanhas publicitárias ajudaram a popularizar ainda mais a imagem do Papai Noel de roupa vermelha. A empresa de refrigerantes Coca-Cola, por exemplo, usou essa versão em anúncios famosos na década de 1930. É um mito comum dizer que a empresa inventou a roupa vermelha, mas ela já existia antes; a publicidade apenas a tornou universal.", "Com o cinema e a televisão, o Papai Noel se espalhou pelo mundo inteiro, ganhando versões locais em cada país. No Brasil, ele se adaptou ao calor de dezembro, mas manteve a roupa de inverno e o trenó. A figura se tornou um dos maiores símbolos do Natal.")),
    ArticleSection("O que o Papai Noel representa?", listOf("Para as crianças, o Papai Noel é a magia do Natal em pessoa: a espera, a carta com pedidos e a surpresa dos presentes na manhã seguinte. Para os adultos, ele representa a generosidade, a infância e a tradição familiar. Mesmo quem não acredita nele como personagem real participa da brincadeira.", "A história do Papai Noel mostra como uma lenda pode atravessar séculos e continentes, mudando de nome, de roupa e de meio de transporte. Ele começou como um santo, virou poema, virou propaganda e virou tradição. E continua, todos os anos, renovando a magia do Natal."))
  ),
  listOf("O Papai Noel tem origem em São Nicolau, bispo generoso do século IV.", "Sua imagem moderna foi fixada por um poema publicado em 1823.", "A publicidade do século XX ajudou a popularizar a roupa vermelha."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "O nome Papai Noel vem do francês Père Noël, que significa pai do Natal, e chegou ao Brasil por influência francesa no século XIX.",
  visualCaption = "Velhinho de barba branca e roupa vermelha com um saco de presentes, ao lado de uma árvore de Natal iluminada.",
  premium = false),

// ===== CULTURA =====
Article(26, "Por que comemoramos o Carnaval?", "Cultura", 5, "🎭", "A maior festa popular do Brasil tem raízes em celebrações antigas de muitos séculos atrás.",
  listOf(
    ArticleSection("As origens antigas da festa", listOf("O Carnaval tem raízes em festas pagãs da Antiguidade, como as celebrações romanas em homenagem ao deus Saturno. Nessas festas, as regras sociais eram temporariamente suspensas, e as pessoas comiam, bebiam e se fantasiavam livremente. Era um momento de inversão, em que escravizados e senhores trocavam de lugar por alguns dias.", "Com a expansão do cristianismo na Europa, a festa foi adaptada ao calendário religioso. O Carnaval passou a ser a celebração que antecede a Quaresma, período de jejum e penitência antes da Páscoa. A palavra carnaval pode vir da expressão latina que significa adeus à carne, pois durante a Quaresma o consumo de carne era evitado.")),
    ArticleSection("A chegada do Carnaval ao Brasil", listOf("O Carnaval chegou ao Brasil com os colonizadores portugueses, no período colonial. A festa era celebrada com o entrudo, uma brincadeira em que as pessoas jogavam água, farinha e ovos umas nas outras. Com o tempo, a festa foi se transformando e incorporando elementos das culturas africana e indígena.", "No século XIX, surgiram os primeiros bailes de máscaras e os desfiles de rua nas grandes cidades. No Rio de Janeiro, a festa cresceu e se organizou, com cordões, blocos e ranchos. O samba, que nascia nas comunidades negras, se tornou a trilha sonora do Carnaval brasileiro.")),
    ArticleSection("O Carnaval moderno", listOf("No século XX, o Carnaval brasileiro ganhou sua forma mais conhecida, com as escolas de samba e os desfiles no Sambódromo. As escolas competem com enredos, fantasias luxuosas e carros alegóricos, em um espetáculo que atrai milhões de espectadores. Ao mesmo tempo, os blocos de rua se espalharam pelas cidades, levando a festa para todos.", "Hoje o Carnaval é uma das maiores festas populares do mundo, movimentando o turismo e a economia de várias cidades. Salvador, Recife e Olinda têm suas próprias tradições, como os trios elétricos, o frevo e o maracatu. Cada região celebra do seu jeito, mas o espírito é o mesmo: alegria, música e liberdade.")),
    ArticleSection("Mais do que uma festa", listOf("O Carnaval é também um momento de expressão cultural e social. Muitas escolas de samba usam seus desfiles para falar de história, política e questões sociais, com enredos que emocionam e provocam reflexão. A festa, que nasceu como uma pausa nas regras, continua sendo um espaço de liberdade e criatividade.", "Para milhões de brasileiros, o Carnaval é parte da identidade nacional. Ele mistura influências europeias, africanas e indígenas em uma celebração única. É a prova de que uma festa antiga pode se reinventar a cada ano, sem perder sua essência."))
  ),
  listOf("O Carnaval tem origem em festas pagãs antigas e foi adaptado ao calendário cristão.", "Ele chegou ao Brasil com os portugueses e se misturou às culturas africana e indígena.", "Hoje é uma das maiores festas populares do mundo, com escolas de samba e blocos de rua."),
  sources = listOf("Encyclopaedia Britannica", "UNESCO"),
  funFact = "O desfile das escolas de samba no Rio de Janeiro só ganhou um espaço fixo, o Sambódromo, na década de 1980.",
  visualCaption = "Desfile de escola de samba com fantasias coloridas, bateria e carro alegórico na avenida.",
  premium = false),

Article(27, "O que é o Dia de los Muertos?", "Cultura", 4, "💀", "No México, a morte é celebrada com flores, comida e memória, e não com medo.",
  listOf(
    ArticleSection("Uma festa para lembrar os que partiram", listOf("O Dia de los Muertos, ou Dia dos Mortos, é uma celebração mexicana em homenagem às pessoas que já faleceram. Ele acontece nos dias 1 e 2 de novembro, coincidindo com o Dia de Todos os Santos e o Dia de Finados da tradição católica. Para as famílias mexicanas, é um momento de reencontro com os entes queridos.", "A crença central da festa é que, nesses dias, as almas dos mortos visitam o mundo dos vivos. Em vez de medo ou tristeza, a celebração é marcada por alegria, música e saudade. As famílias preparam oferendas para receber os espíritos com aquilo que eles mais gostavam em vida.")),
    ArticleSection("As origens da celebração", listOf("O Dia de los Muertos mistura tradições dos povos indígenas do México, como os astecas, com a fé católica trazida pelos espanhóis. Os povos originários já realizavam rituais em homenagem aos mortos há milhares de anos, com oferendas e festas. Com a colonização, esses rituais se fundiram às datas católicas.", "O resultado é uma festa única, que combina elementos pré-hispânicos e europeus. A morte, para essas culturas, não é vista como um fim absoluto, mas como parte do ciclo da vida. Celebrar os mortos é também celebrar a vida e a memória.")),
    ArticleSection("Ofrendas, flores e caveiras", listOf("As ofrendas são altares montados nas casas e nos cemitérios, com fotos dos falecidos, velas, flores e comidas favoritas. A flor mais usada é o cempasúchil, de cor laranja intensa, que se acredita guiar as almas com sua cor e seu perfume. Pão de morto, frutas e bebidas também fazem parte da oferenda.", "As caveiras de açúcar e as imagens de esqueletos, conhecidas como calaveras, são símbolos famosos da festa. Elas aparecem em doces, fantasias e decorações, sempre com um tom alegre e colorido. A figura mais conhecida é La Catrina, uma caveira elegante criada por um artista mexicano no início do século XX.")),
    ArticleSection("Uma festa reconhecida no mundo", listOf("O Dia de los Muertos foi reconhecido pela UNESCO como Patrimônio Cultural Imaterial da Humanidade. A festa se espalhou para além do México, sendo celebrada por comunidades mexicanas em vários países. Filmes e animações ajudaram a apresentar a tradição para o mundo inteiro.", "Mais do que uma festa colorida, o Dia de los Muertos é uma lição sobre memória e afeto. Ele mostra que lembrar de quem partiu pode ser um ato de amor e de celebração. É uma forma diferente, e muito bonita, de lidar com a morte."))
  ),
  listOf("O Dia de los Muertos é uma festa mexicana em homenagem aos mortos, celebrada em 1 e 2 de novembro.", "A festa mistura tradições indígenas e católicas.", "As ofrendas, com flores e comidas, recebem as almas dos entes queridos."),
  sources = listOf("UNESCO", "National Geographic"),
  funFact = "A flor cempasúchil é tão importante na festa que os mexicanos plantam milhões delas todos os anos para o Dia de los Muertos.",
  visualCaption = "Altar colorido com flores laranja, velas, fotos e caveiras de açúcar enfeitadas.",
  premium = false),

Article(28, "A origem do chá", "Cultura", 4, "🍵", "A bebida mais consumida do mundo depois da água nasceu de um acidente na China antiga.",
  listOf(
    ArticleSection("A lenda do imperador e a folha caída", listOf("Segundo uma lenda chinesa, o chá foi descoberto há milhares de anos pelo imperador Shen Nong. Ele estava fervendo água quando algumas folhas de uma planta caíram na panela, tingindo a água e perfumando a bebida. O imperador provou e gostou do sabor, e o chá nasceu por acidente.", "A lenda é bonita, mas os historiadores acreditam que o consumo do chá foi se desenvolvendo aos poucos, ao longo de séculos. As folhas da planta Camellia sinensis já eram usadas na medicina tradicional chinesa. Com o tempo, a bebida passou a ser apreciada também pelo sabor e pelo efeito revigorante.")),
    ArticleSection("O chá se espalha pela Ásia", listOf("Na China, o chá se tornou parte da cultura, da filosofia e da cerimônia. Durante a dinastia Tang, há mais de mil anos, o consumo do chá se popularizou e surgiram os primeiros livros sobre seu preparo. O chá passou a ser servido em encontros sociais, templos e cerimônias.", "Dois séculos depois, o chá chegou ao Japão, levado por monges budistas, e deu origem à famosa cerimônia do chá japonesa. A bebida também se espalhou por rotas comerciais, como a Rota da Seda, chegando a outros países da Ásia. Cada cultura adaptou o chá ao seu jeito, criando novas formas de preparo.")),
    ArticleSection("A chegada ao Ocidente", listOf("O chá chegou à Europa no século XVII, trazido por comerciantes portugueses e holandeses. No início, era uma bebida cara, consumida apenas pela elite. Na Inglaterra, o chá se popularizou aos poucos e se tornou um hábito nacional, com o famoso chá da tarde.", "O comércio do chá foi tão importante que influenciou a política e a economia mundial. Um dos episódios mais famosos é a Festa do Chá de Boston, no século XVIII, quando colonos americanos jogaram carregamentos de chá no mar em protesto contra impostos britânicos. O chá, que parecia só uma bebida, estava no centro de um conflito histórico.")),
    ArticleSection("O chá hoje", listOf("Hoje o chá é a bebida mais consumida do mundo depois da água. Existem milhares de variedades, do chá verde ao chá preto, do chá branco ao oolong, todos feitos da mesma planta, mas com processamentos diferentes. O que muda é o tempo de fermentação, a secagem e o preparo.", "Além do sabor, o chá carrega significados culturais em muitos países. Ele é símbolo de hospitalidade, de calma e de encontro. De uma folha caída em uma panela na China antiga, o chá se tornou um ritual universal."))
  ),
  listOf("O chá nasceu na China, segundo a lenda, por acidente, há milhares de anos.", "A bebida se espalhou pela Ásia e chegou à Europa no século XVII.", "Hoje o chá é a bebida mais consumida do mundo depois da água."),
  sources = listOf("Encyclopaedia Britannica", "National Geographic"),
  funFact = "Todos os chás verdadeiros, verde, preto, branco e oolong, vêm da mesma planta, a Camellia sinensis; o que muda é o processamento das folhas.",
  visualCaption = "Xícara de chá com vapor subindo, ao lado de folhas verdes e um bule oriental.",
  premium = false),

// ===== MÚSICA =====
Article(29, "Como o samba nasceu?", "Música", 5, "🥁", "O ritmo mais brasileiro nasceu nos terreiros, nas rodas e nas casas do Rio de Janeiro.",
  listOf(
    ArticleSection("As raízes africanas", listOf("O samba nasceu da cultura dos africanos escravizados trazidos para o Brasil. Eles trouxeram ritmos, danças e instrumentos de percussão, como o batuque, que se misturaram às tradições europeias e indígenas. Nas senzalas e depois nas comunidades negras, a música era uma forma de resistência, fé e celebração.", "Depois da abolição da escravidão, no final do século XIX, muitos negros migraram para o Rio de Janeiro, então capital do Brasil. Eles se estabeleceram em bairros como a Cidade Nova e a região conhecida como Pequena África. Foi ali, nas casas e nos terreiros, que o samba começou a tomar forma.")),
    ArticleSection("A casa de Tia Ciata", listOf("Um dos lugares mais importantes para o nascimento do samba foi a casa de Tia Ciata, uma baiana que recebia músicos, religiosos e amigos para festas e rodas de música. Em sua casa, o samba de roda da Bahia se encontrava com outros ritmos urbanos, e os músicos experimentavam novas melodias e letras.", "Foi nesse ambiente que surgiu Pelo Telefone, considerada a primeira música registrada como samba, em 1917. A canção, de Donga e Mauro de Almeida, fez sucesso imediato e ajudou a espalhar o samba para além das comunidades negras. O ritmo começava a conquistar o Brasil.")),
    ArticleSection("Do morro para o rádio", listOf("Nas décadas seguintes, o samba se espalhou pelos morros cariocas e ganhou novos estilos, como o samba de enredo, o samba-canção e a bossa nova. Compositores como Cartola, Noel Rosa e Pixinguinha se tornaram nomes fundamentais da música brasileira. O rádio, que se popularizava, levou o samba para todo o país.", "O samba também se tornou a trilha sonora do Carnaval, com as escolas de samba que surgiram no final dos anos 1920. A música, que antes era marginalizada, passou a ser reconhecida como símbolo nacional. O Brasil e o samba se tornaram inseparáveis no imaginário do mundo.")),
    ArticleSection("O samba hoje", listOf("Hoje o samba tem muitas vertentes, do samba de roda ao pagode, do samba-enredo ao samba de raiz. Ele continua vivo nas rodas de samba, nos bares, nas escolas e nas festas populares. Novos artistas mantêm a tradição e ao mesmo tempo reinventam o ritmo.", "O samba é também patrimônio cultural do Brasil, reconhecido oficialmente pelo seu valor histórico. Mais do que um gênero musical, ele é uma expressão da identidade brasileira. Nasceu da mistura de culturas e continua a contar a história do povo que o criou."))
  ),
  listOf("O samba nasceu da cultura africana trazida para o Brasil, no Rio de Janeiro.", "A casa de Tia Ciata foi um dos berços do samba, no início do século XX.", "Pelo Telefone, de 1917, é considerada a primeira música registrada como samba."),
  sources = listOf("Encyclopaedia Britannica", "Instituto do Patrimônio Histórico e Artístico Nacional"),
  funFact = "A palavra samba pode ter origem no termo africano semba, que era um tipo de dança e ritmo trazido pelos povos bantos.",
  visualCaption = "Roda de samba com tamborins, pandeiros e violão, em uma praça ao entardecer.",
  premium = false),

Article(30, "Por que algumas músicas grudam na cabeça?", "Música", 4, "🎵", "Aquela melodia que não sai da cabeça tem nome: earworm, ou verme de ouvido.",
  listOf(
    ArticleSection("O que é um earworm?", listOf("Sabe aquela música que fica repetindo na sua cabeça sem parar, mesmo quando você não quer? Em inglês, esse fenômeno se chama earworm, que pode ser traduzido como verme de ouvido. Os cientistas chamam isso de imagem musical involuntária, e quase todo mundo já passou por isso.", "O earworm acontece quando o cérebro repete uma melodia automaticamente, como se fosse um disco riscado. Não é um problema de saúde, e sim um funcionamento normal da memória musical. Algumas músicas têm mais chance de grudar do que outras, e a ciência já descobriu por quê.")),
    ArticleSection("O que faz uma música grudar?", listOf("Músicas que grudam costumam ter melodias simples, repetitivas e fáceis de cantarolar. Refrões curtos, ritmos marcantes e repetições ajudam o cérebro a memorizar a música rapidamente. É por isso que jingles de propaganda e músicas pop são campeões de earworm.", "Outro fator é a surpresa: melodias com uma pequena variação inesperada chamam mais atenção do cérebro. Estudos mostram que músicas em ritmo moderado, nem muito lentas nem muito rápidas, também grudam mais facilmente. O cérebro gosta de padrões, mas também de pequenas quebras de expectativa.")),
    ArticleSection("Quando os earworms aparecem?", listOf("Os earworms costumam aparecer em momentos de tédio, cansaço ou distração, como no banho, no trânsito ou antes de dormir. Isso acontece porque o cérebro, sem uma tarefa exigente, começa a repetir músicas que ouviu recentemente. Ouvir uma música pela manhã pode fazer com que ela acompanhe você o dia inteiro.", "Emoções também influenciam: músicas ligadas a lembranças fortes, alegres ou nostálgicas têm mais chance de voltar à cabeça. O estresse e a ansiedade podem aumentar a frequência dos earworms. Por outro lado, estar concentrado em uma tarefa difícil costuma afastá-los.")),
    ArticleSection("Como se livrar de uma música grudada?", listOf("A forma mais eficaz de se livrar de um earworm é ouvir a música inteira, do início ao fim. Isso acontece porque o cérebro repete a melodia como se tentasse completá-la, e ouvir a versão completa satisfaz essa necessidade. Cantarolar a música em voz alta também pode ajudar.", "Outra estratégia é distrair o cérebro com outra música ou com uma tarefa que exija atenção, como um quebra-cabeça ou uma leitura. Mascar chiclete também já foi apontado em estudos como um truque que pode reduzir os earworms. O mais importante é lembrar que eles passam sozinhos, e que são um sinal de que sua memória musical está funcionando bem."))
  ),
  listOf("Earworm é o nome do fenômeno da música que fica repetindo na cabeça.", "Melodias simples, repetitivas e com refrão marcante grudam mais fácil.", "Ouvir a música inteira é uma das formas mais eficazes de se livrar do earworm."),
  sources = listOf("BBC", "Encyclopaedia Britannica"),
  funFact = "Estudos mostram que a maioria das pessoas tem um earworm pelo menos uma vez por semana, e que músicas pop são as mais comuns.",
  visualCaption = "Fone de ouvido com notas musicais flutuando ao redor da cabeça de uma pessoa distraída.",
  premium = false),

Article(31, "A história do rock", "Música", 5, "🎸", "Do blues e do country ao estádio lotado: como o rock virou a trilha sonora do século XX.",
  listOf(
    ArticleSection("As origens do rock", listOf("O rock nasceu nos Estados Unidos, em meados do século XX, da mistura de vários estilos musicais. O rhythm and blues, criado por artistas negros, se encontrou com o country, a música dos brancos do sul, e com o gospel das igrejas. Dessa mistura surgiu uma música nova, com ritmo acelerado, guitarra elétrica e energia jovem.", "No início, essa música era chamada de rock and roll, e era vista como uma novidade rebelde. Artistas como Chuck Berry criaram riffs de guitarra que se tornaram a assinatura do gênero. O rock and roll falava de carros, dança, namoro e liberdade, temas que atraíam os jovens da época.")),
    ArticleSection("Elvis e a explosão do rock", listOf("Na década de 1950, Elvis Presley se tornou o maior símbolo do rock and roll. Com sua voz, seu jeito de dançar e sua presença de palco, ele levou o rock para a televisão e para o cinema. Elvis misturava o blues negro com o country branco, e sua música chegava a públicos que antes não se misturavam.", "O sucesso de Elvis abriu caminho para uma geração de artistas e para a indústria do rock. O gênero se espalhou pelos Estados Unidos e depois pelo mundo, e os jovens passaram a se identificar com uma música que era deles. O rock se tornou um fenômeno cultural, e não apenas musical.")),
    ArticleSection("Beatles, Stones e a invasão britânica", listOf("Na década de 1960, bandas britânicas como os Beatles e os Rolling Stones levaram o rock a um novo patamar. Os Beatles, que começaram tocando em pequenos clubes, se tornaram o grupo mais famoso do mundo, com músicas que misturavam rock, pop e experimentação. Os Rolling Stones trouxeram uma atitude mais rebelde e um som mais cru.", "A chamada invasão britânica transformou o rock em um fenômeno global. Surgiram novos estilos, como o rock psicodélico, o folk rock e o hard rock. O rock passou a ser também uma forma de protesto, com letras sobre guerra, liberdade e mudanças sociais.")),
    ArticleSection("O rock se reinventa", listOf("Nas décadas seguintes, o rock se dividiu em dezenas de estilos, do punk ao heavy metal, do rock progressivo ao rock alternativo. Bandas como Led Zeppelin, Pink Floyd, Queen e depois Nirvana e U2 mostraram que o rock podia ser pesado, experimental, pop ou político. Cada geração encontrou no rock uma forma de se expressar.", "Hoje o rock convive com outros gêneros, mas continua influente e presente em festivais, filmes e rádios. Sua história é a história de uma música que nasceu da mistura de culturas e nunca parou de se reinventar. Do pequeno clube ao estádio lotado, o rock segue como um dos maiores legados da música popular."))
  ),
  listOf("O rock nasceu nos Estados Unidos, da mistura de rhythm and blues, country e gospel.", "Elvis Presley popularizou o rock and roll na década de 1950.", "Beatles e Rolling Stones levaram o rock ao mundo na década de 1960."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "Chuck Berry é considerado um dos pais do rock, e seu riff em Johnny B. Goode é um dos mais imitados da história da música.",
  visualCaption = "Guitarrista em um palco com luzes coloridas, plateia com as mãos para o alto.",
  premium = false),

// ===== CINEMA =====
Article(32, "Como surgiu o cinema?", "Cinema", 5, "🎬", "Da fotografia em movimento à primeira sessão pública, o cinema nasceu como uma invenção mágica.",
  listOf(
    ArticleSection("A busca pela imagem em movimento", listOf("Antes do cinema, os inventores já tentavam criar a ilusão de movimento com brinquedos ópticos. Aparelhos como o zootrópio usavam desenhos em sequência e um disco giratório para simular uma cena animada. A fotografia, inventada no século XIX, deu o passo seguinte: registrar imagens reais em sequência.", "O problema era projetar essas imagens para um público. Vários inventores trabalhavam ao mesmo tempo em soluções para filmar e exibir cenas em movimento. A corrida tecnológica estava aberta, e o prêmio seria a criação de uma nova arte.")),
    ArticleSection("Os irmãos Lumière e a primeira sessão", listOf("Os irmãos Auguste e Louis Lumière, na França, criaram o cinematógrafo, um aparelho que filmava, revelava e projetava imagens. Em dezembro de 1895, eles fizeram a primeira sessão pública de cinema em Paris, exibindo curtas-metragens de poucos segundos. O filme mais famoso da sessão mostrava operários saindo de uma fábrica.", "Outra cena famosa era a chegada de um trem à estação, que segundo a lenda fez o público se assustar e se afastar da tela. A história provavelmente é exagerada, mas mostra o impacto da novidade. Pela primeira vez, as pessoas viam imagens reais em movimento, projetadas em tamanho grande.")),
    ArticleSection("Thomas Edison e a disputa", listOf("Nos Estados Unidos, Thomas Edison também trabalhava com imagens em movimento, com seu aparelho chamado cinetoscópio. A diferença é que o aparelho de Edison era individual: uma pessoa por vez olhava por uma lente para ver um filme curto. O cinematógrafo dos Lumière, que projetava para muitas pessoas ao mesmo tempo, acabou vencendo a disputa.", "Rapidamente, o cinema se espalhou pelo mundo, com salas de exibição, cineastas e estúdios. Os primeiros filmes eram mudos, curtos e sem história elaborada, mostrando cenas do cotidiano, truques e paisagens. O público, fascinado, voltava sempre para ver a novidade.")),
    ArticleSection("Do circo à arte", listOf("No início, muita gente achava que o cinema seria uma moda passageira, como um brinquedo de feira. Mas cineastas começaram a contar histórias, criar personagens e experimentar com a câmera. O cinema deixou de ser apenas uma curiosidade técnica e se tornou uma forma de arte.", "Em pouco mais de um século, o cinema passou do mudo ao sonoro, do preto e branco à cor, da película ao digital. Ele se tornou uma das artes mais populares do mundo, capaz de emocionar milhões de pessoas ao mesmo tempo. Tudo começou com alguns segundos de operários saindo de uma fábrica em Paris."))
  ),
  listOf("A primeira sessão pública de cinema foi feita pelos irmãos Lumière, em Paris, em 1895.", "O cinematógrafo projetava imagens para muitas pessoas ao mesmo tempo.", "Os primeiros filmes eram curtos, mudos e mostravam cenas do cotidiano."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "O filme da chegada do trem, exibido pelos Lumière, durava menos de um minuto e é um dos filmes mais famosos da história do cinema.",
  visualCaption = "Primeira sessão de cinema: plateia em poltronas olhando para uma tela com um trem chegando à estação.",
  premium = false),

Article(33, "Por que filmes têm 24 quadros por segundo?", "Cinema", 4, "🎞️", "O número que define o movimento no cinema é um equilíbrio entre ilusão, som e economia.",
  listOf(
    ArticleSection("A ilusão do movimento", listOf("O cinema funciona com uma ilusão de ótica: uma sequência de imagens fixas, exibidas rapidamente, parece se mover. Isso acontece porque o cérebro retém cada imagem por uma fração de segundo, ligando uma à outra. Quando as imagens passam rápido o suficiente, vemos movimento contínuo, e não fotos separadas.", "No início do cinema, os filmes eram rodados em velocidades variadas, muitas vezes entre 16 e 18 quadros por segundo. Isso era suficiente para criar movimento, mas a imagem podia parecer tremida ou acelerada. Os projectionistas ajustavam a velocidade na hora, e cada sessão podia ser um pouco diferente.")),
    ArticleSection("A chegada do som", listOf("Tudo mudou no final dos anos 1920, com a chegada do cinema sonoro. Para que o som ficasse sincronizado com a imagem, era preciso uma velocidade padrão e constante. Depois de testes, a indústria escolheu 24 quadros por segundo como o padrão.", "A escolha foi um equilíbrio entre qualidade e custo. Com mais quadros por segundo, o movimento ficaria mais suave, mas o filme gastaria muito mais película, o que encarecia a produção. Com menos quadros, o som ficaria instável e a imagem, tremida. Os 24 quadros eram o suficiente para um som claro e um movimento aceitável.")),
    ArticleSection("Por que o padrão continua?", listOf("Mesmo com a chegada do cinema digital, que não usa mais película, o padrão de 24 quadros por segundo continua. Ele se tornou parte da estética do cinema, criando aquele aspecto de filme que o público reconhece. Velocidades maiores, como 48 ou 60 quadros por segundo, deixam a imagem mais nítida, mas muitos espectadores acham que ela parece mais com televisão do que com cinema.", "Alguns diretores experimentaram taxas maiores, e o debate continua até hoje. Para a maioria dos filmes, porém, os 24 quadros permanecem como a escolha clássica. É um padrão que nasceu de uma necessidade técnica e virou uma marca da linguagem cinematográfica.")),
    ArticleSection("E a televisão e os games?", listOf("A televisão e os videogames usam taxas diferentes, geralmente 30 ou 60 quadros por segundo. Isso acontece porque a TV foi feita para transmissões ao vivo e telas menores, onde a fluidez é mais importante. Os games precisam de taxas altas para responder rápido aos comandos do jogador.", "O cinema, por outro lado, busca uma sensação mais sonhadora e artística. Os 24 quadros por segundo criam um leve desfoque de movimento que o cérebro interpreta como cinema. É a prova de que, no cinema, a imperfeição técnica pode virar estilo."))
  ),
  listOf("O cinema cria movimento exibindo imagens fixas em sequência rápida.", "O padrão de 24 quadros foi fixado com a chegada do cinema sonoro, no final dos anos 1920.", "A taxa de 24 quadros virou parte da estética clássica do cinema."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "Alguns filmes recentes foram rodados a 48 quadros por segundo, o dobro do padrão, mas a novidade dividiu a opinião do público.",
  visualCaption = "Rolo de filme com fotogramas em sequência mostrando um corredor em movimento.",
  premium = false),

Article(34, "A origem dos efeitos especiais", "Cinema", 5, "✨", "Antes do computador, os truques de câmera já faziam o impossível acontecer na tela.",
  listOf(
    ArticleSection("Os truques de Georges Méliès", listOf("Os efeitos especiais nasceram junto com o cinema, com o cineasta francês Georges Méliès, no final do século XIX. Méliès era mágico antes de ser cineasta, e levou seus truques de palco para a tela. Ele descobriu que parar a câmera, trocar um objeto de lugar e voltar a filmar criava a ilusão de desaparecimento.", "Seu filme mais famoso é Viagem à Lua, de 1902, em que uma nave espacial acerta o olho da Lua. Méliès usava cenários pintados, maquetes, sobreposição de imagens e cortes invisíveis. Ele provou que o cinema podia mostrar o impossível, e não apenas a realidade.")),
    ArticleSection("Maquetes, monstros e miniaturas", listOf("Ao longo do século XX, os efeitos especiais evoluíram com maquetes, miniaturas e animação quadro a quadro. Filmes de monstros e ficção científica usavam modelos em escala para criar cidades, naves e criaturas. A técnica de stop motion, em que um boneco é fotografado em várias posições, deu vida a criaturas como King Kong.", "Outra técnica famosa foi a tela verde, que permite filmar atores em estúdio e depois colocá-los em qualquer cenário. Com a projeção traseira, atores podiam parecer estar dirigindo um carro ou voando, sem sair do estúdio. Esses truques exigiam paciência e habilidade, e muitos eram feitos à mão, quadro por quadro.")),
    ArticleSection("A revolução digital", listOf("A grande revolução dos efeitos especiais veio com o computador, a partir dos anos 1980 e 1990. Filmes como Jurassic Park, de 1993, mostraram dinossauros criados digitalmente que pareciam reais. O público ficou impressionado, e a computação gráfica se tornou parte central do cinema.", "Com o CGI, abriu-se um mundo novo: criaturas impossíveis, mundos inteiros e cenas que seriam perigosas ou caras demais para filmar de verdade. Filmes de super-heróis, fantasia e ficção científica passaram a depender dos efeitos digitais. Ao mesmo tempo, muitos diretores continuam usando efeitos práticos, como maquetes e maquiagem, para dar mais realismo às cenas.")),
    ArticleSection("O futuro dos efeitos especiais", listOf("Hoje os efeitos especiais combinam técnicas antigas e novas, com captura de movimento, inteligência artificial e telas de LED que criam cenários em tempo real. Atores podem interpretar personagens digitais, e cenários virtuais reagem à câmera como se fossem reais. A fronteira entre o real e o digital fica cada vez mais difícil de perceber.", "Mas a essência dos efeitos especiais não mudou desde Méliès: fazer o público acreditar no impossível. Seja com um truque de câmera, uma maquete ou um dinossauro digital, o objetivo é o mesmo. O cinema continua sendo, antes de tudo, uma máquina de sonhos."))
  ),
  listOf("Os efeitos especiais nasceram com Georges Méliès, no final do século XIX.", "Maquetes, stop motion e tela verde foram técnicas clássicas do século XX.", "O CGI revolucionou o cinema a partir dos anos 1990, com filmes como Jurassic Park."),
  sources = listOf("Encyclopaedia Britannica", "BBC"),
  funFact = "Em Viagem à Lua, de 1902, a imagem da nave acertando o olho da Lua se tornou um dos ícones mais famosos da história do cinema.",
  visualCaption = "Cenário de filme com nave espacial em miniatura diante de uma Lua desenhada, cercada por estrelas.",
  premium = false),
)
class MainActivity : ComponentActivity() {
    private var billingEntitlement by mutableStateOf(false)
    private var entitlementKnown by mutableStateOf(false)
    private var demoPremium by mutableStateOf(false)
    private var products by mutableStateOf<List<PremiumProduct>>(emptyList())
    private var billingReady by mutableStateOf(false)
    private var billingStatus by mutableStateOf<String?>(null)
    private lateinit var billing: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("curiomundo", MODE_PRIVATE)
        demoPremium = BuildConfig.DEBUG && prefs.getBoolean("demoPremium", false)
        // Assinatura desligada durante os testes: o Billing só é
        // inicializado quando PREMIUM_ENABLED for true.
        if (PREMIUM_ENABLED) {
            billing = BillingManager(
                context = this,
                onProducts = { products = it },
                onEntitlement = { active, known ->
                    billingEntitlement = active
                    entitlementKnown = known
                },
                onStatus = { billingStatus = it },
                onReady = { billingReady = it }
            )
        }
        setContent {
            val initial = Profile(
                name = prefs.getString("name", "") ?: "",
                interests = prefs.getStringSet("interests", emptySet())?.toSet() ?: emptySet(),
                premium = prefs.getBoolean("premium", false),
                onboardingDone = prefs.getBoolean("onboarding", false)
            )
            val initialProgress = Progress(
                read = prefs.getStringSet("read", emptySet())?.toSet() ?: emptySet(),
                quizDone = prefs.getStringSet("quiz", emptySet())?.toSet() ?: emptySet(),
                saved = prefs.getStringSet("saved", emptySet())?.toSet() ?: emptySet(),
                streak = prefs.getInt("streak", 0),
                lastDay = prefs.getString("lastDay", "") ?: "",
                activeDays = prefs.getStringSet("activeDays", emptySet())?.toSet() ?: emptySet(),
                dailyPoints = prefs.getInt("dailyPoints", 0),
                pointsDay = prefs.getString("pointsDay", "") ?: ""
            )
            CurioMundoApp(
                initial = initial,
                initialProgress = initialProgress,
                // Com a assinatura desligada, todo mundo tem acesso livre.
                premiumEntitlement = if (PREMIUM_ENABLED) billingEntitlement || demoPremium else true,
                entitlementKnown = if (PREMIUM_ENABLED) entitlementKnown || demoPremium else true,
                products = products,
                billingReady = billingReady,
                billingStatus = billingStatus,
                onPurchase = { if (PREMIUM_ENABLED && ::billing.isInitialized) billing.purchase(this, it) },
                onRestore = { if (PREMIUM_ENABLED && ::billing.isInitialized) billing.restore() },
                onRefreshProducts = { if (PREMIUM_ENABLED && ::billing.isInitialized) billing.refreshProducts() },
                onManageSubscription = { openSubscriptionManagement() },
                onDemoUnlock = {
                    if (BuildConfig.DEBUG) {
                        demoPremium = true
                        prefs.edit().putBoolean("demoPremium", true).apply()
                    }
                },
                onClearStatus = { billingStatus = null },
                saveProfile = { p ->
                    prefs.edit().putString("name", p.name).putStringSet("interests", p.interests)
                        .putBoolean("premium", p.premium).putBoolean("onboarding", p.onboardingDone).apply()
                },
                saveProgress = { p ->
                    prefs.edit().putStringSet("read", p.read).putStringSet("quiz", p.quizDone)
                        .putStringSet("saved", p.saved).putInt("streak", p.streak)
                        .putString("lastDay", p.lastDay).putStringSet("activeDays", p.activeDays)
                        .putInt("dailyPoints", p.dailyPoints)
                        .putString("pointsDay", p.pointsDay).apply()
                }
            )
        }
    }

    override fun onDestroy() {
        if (::billing.isInitialized) billing.close()
        super.onDestroy()
    }

    private fun openSubscriptionManagement() {
        runCatching {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/account/subscriptions?package=$packageName")
                )
            )
        }
    }
}

private enum class Screen { Onboarding, Home, Article, Quiz, Result, Premium, Progress }

@Composable
fun CurioMundoApp(
    initial: Profile,
    initialProgress: Progress,
    premiumEntitlement: Boolean,
    entitlementKnown: Boolean,
    products: List<PremiumProduct>,
    billingReady: Boolean,
    billingStatus: String?,
    onPurchase: (PremiumPlan) -> Unit,
    onRestore: () -> Unit,
    onRefreshProducts: () -> Unit,
    onManageSubscription: () -> Unit,
    onDemoUnlock: () -> Unit,
    onClearStatus: () -> Unit,
    saveProfile: (Profile) -> Unit,
    saveProgress: (Progress) -> Unit
) {
    var profile by remember { mutableStateOf(initial) }
    var progress by remember { mutableStateOf(initialProgress) }
    var screen by remember { mutableStateOf(if (initial.onboardingDone) Screen.Home else Screen.Onboarding) }
    var tab by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Article?>(null) }
    var pendingArticle by remember { mutableStateOf<Article?>(null) }
    var quizScore by remember { mutableIntStateOf(0) }
    var quizPoints by remember { mutableIntStateOf(0) }
    var exploreCategory by remember { mutableStateOf("Todos") }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(premiumEntitlement, entitlementKnown) {
        if (entitlementKnown && profile.premium != premiumEntitlement) {
            val next = profile.copy(premium = premiumEntitlement)
            profile = next
            saveProfile(next)
        }
    }

    fun updateProfile(p: Profile) { profile = p; saveProfile(p) }
    fun updateProgress(p: Progress) { progress = p; saveProgress(p) }

    fun openArticle(a: Article) {
        if (a.premium && !profile.premium) {
            pendingArticle = a
            screen = Screen.Premium
        } else {
            selected = a
            screen = Screen.Article
        }
    }
    fun toggleSave(id: Int) {
        val key = id.toString()
        val next = if (key in progress.saved) progress.saved - key else progress.saved + key
        updateProgress(progress.copy(saved = next))
    }
    fun completeRead(a: Article) {
        val key = a.id.toString()
        val next = recordActivity(progress).copy(read = progress.read + key)
        updateProgress(next)
        screen = Screen.Quiz
    }
    fun finishQuiz(a: Article, score: Int) {
        quizScore = score
        val key = a.id.toString()
        val today = todayKey()
        val base = if (progress.pointsDay == today) progress.dailyPoints else 0
        val already = key in progress.quizDone
        val earned = if (already) 0 else (score * 10).coerceAtMost((30 - base).coerceAtLeast(0))
        quizPoints = earned
        val withActivity = recordActivity(progress)
        updateProgress(
            withActivity.copy(
                quizDone = withActivity.quizDone + key,
                dailyPoints = base + earned,
                pointsDay = today
            )
        )
        screen = Screen.Result
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, secondary = Teal, background = Cream, surface = Paper, onSurface = Ink)) {
        Surface(Modifier.fillMaxSize(), color = Cream) {
            when (screen) {
                Screen.Onboarding -> OnboardingScreen(
                    initialName = profile.name,
                    initialInterests = profile.interests,
                    startStep = if (profile.onboardingDone) 2 else 0,
                    onCancel = if (profile.onboardingDone) {
                        { screen = Screen.Home }
                    } else {
                        null
                    },
                    onDone = { name, interests ->
                        updateProfile(profile.copy(name = name, interests = interests, onboardingDone = true))
                        screen = Screen.Home
                    }
                )
                Screen.Home -> HomeShell(
                    profile = profile, progress = progress, tab = tab, onTab = { tab = it },
                    exploreCategory = exploreCategory, onCategory = { exploreCategory = it },
                    search = search, onSearch = { search = it },
                    onOpen = { openArticle(it) }, onSave = { toggleSave(it.id) },
                    onOpenPremium = { screen = Screen.Premium },
                    onOpenProgress = { screen = Screen.Progress },
                    onEditInterests = { screen = Screen.Onboarding }
                )
                Screen.Article -> ArticleScreen(
                    article = selected!!, saved = selected!!.id.toString() in progress.saved,
                    onBack = { screen = Screen.Home }, onSave = { toggleSave(selected!!.id) },
                    onReadDone = { completeRead(selected!!) }
                )
                Screen.Quiz -> QuizScreen(article = selected!!, onBack = { screen = Screen.Article }, onFinish = { finishQuiz(selected!!, it) })
                Screen.Result -> ResultScreen(
                    article = selected!!, score = quizScore, points = quizPoints,
                    onProgress = { screen = Screen.Progress }, onHome = { screen = Screen.Home }
                )
                Screen.Premium -> PremiumScreen(
                    isPremium = profile.premium,
                    products = products,
                    billingReady = billingReady,
                    status = billingStatus,
                    pendingTitle = pendingArticle?.title,
                    onPurchase = onPurchase,
                    onRestore = onRestore,
                    onRefresh = onRefreshProducts,
                    onManage = onManageSubscription,
                    onDemoUnlock = onDemoUnlock,
                    onClose = {
                        pendingArticle = null
                        onClearStatus()
                        screen = Screen.Home
                    },
                    onContinue = {
                        val pending = pendingArticle
                        pendingArticle = null
                        onClearStatus()
                        if (pending != null) {
                            selected = pending
                            screen = Screen.Article
                        } else {
                            screen = Screen.Home
                        }
                    }
                )
                Screen.Progress -> ProgressScreen(
                    progress = progress,
                    isPremium = profile.premium,
                    interests = profile.interests,
                    onBack = { screen = Screen.Home },
                    onOpen = { openArticle(it) },
                    onSave = { toggleSave(it.id) },
                    onOpenPremium = { screen = Screen.Premium }
                )
            }
        }
    }
}
@Composable
fun OnboardingScreen(
    initialName: String,
    initialInterests: Set<String>,
    startStep: Int = 0,
    onCancel: (() -> Unit)? = null,
    onDone: (String, Set<String>) -> Unit
) {
    var step by remember { mutableIntStateOf(startStep.coerceIn(0, 2)) }
    var name by remember { mutableStateOf(initialName) }
    var picked by remember { mutableStateOf(initialInterests) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF4F1FF), Color(0xFFEAFBF8), Cream)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Purple), contentAlignment = Alignment.Center) {
                    Text("C", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text("CurioMundo", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Ink); Text("Um mundo inteiro para descobrir", color = Muted, fontSize = 13.sp) }
                if (onCancel != null) {
                    IconButton(onClick = onCancel) { Icon(Icons.Default.Close, "Fechar", tint = Muted) }
                }
            }
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Purple, trackColor = Color(0xFFDCD5FF))
            Spacer(Modifier.height(28.dp))

            when (step) {
                0 -> {
                    Text("Aprenda algo incrível\ntodos os dias.", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 40.sp)
                    Spacer(Modifier.height(14.dp))
                    Text("Curiosidades sobre o mundo, ciência, história, natureza e muito mais — em pílulas rápidas que viciam de um jeito bom.", color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("🌍 Mundo", "🔬 Ciência", "🧠 Mente", "🪐 Espaço").forEach {
                            Box(Modifier.clip(RoundedCornerShape(100.dp)).background(Paper).border(1.dp, Color(0xFFE6E2F8), RoundedCornerShape(100.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(it, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(30.dp))
                    FeatureRow("✨", "Conteúdo que prende", "Explicações claras, rápidas e memoráveis.")
                    FeatureRow("🎯", "Feito para você", "Escolha seus assuntos favoritos.")
                    FeatureRow("🔥", "Hábito gostoso", "Leitura + quiz + sequência diária.")
                }
                1 -> {
                    Text("Como podemos\nte chamar?", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 38.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Isso deixa sua experiência mais pessoal.", color = Muted, fontSize = 15.sp)
                    Spacer(Modifier.height(24.dp))
                    OutlinedTextField(
                        value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Seu nome") }, singleLine = true, shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, focusedBorderColor = Purple)
                    )
                }
                2 -> {
                    Text("O que te deixa\ncurioso?", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 38.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Escolha pelo menos 3 assuntos. Você pode mudar depois.", color = Muted, fontSize = 15.sp)
                    Spacer(Modifier.height(18.dp))
                    topics.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { t ->
                                val on = t.name in picked
                                Box(
                                    Modifier.weight(1f).padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp))
                                        .background(if (on) SoftPurple else Paper)
                                        .border(if (on) 2.dp else 1.dp, if (on) Purple else Color(0xFFE6E2F8), RoundedCornerShape(20.dp))
                                        .clickable { picked = if (on) picked - t.name else picked + t.name }
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text(t.emoji, fontSize = 24.sp)
                                        Spacer(Modifier.height(8.dp))
                                        Text(t.name, fontWeight = FontWeight.Bold, color = Ink)
                                        Text(t.blurb, fontSize = 11.sp, color = Muted, lineHeight = 15.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text("${topicArticleCount(t.name)} curiosidades", fontSize = 11.sp, color = Color(t.color), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (step < 2) step++ else onDone(name.trim().ifBlank { "Explorador" }, picked.ifEmpty { setOf("Ciência", "Espaço", "História") })
                },
                enabled = step != 2 || picked.size >= 3,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple, disabledContainerColor = Color(0xFFCFC7F5))
            ) {
                Text(if (step < 2) "Continuar" else if (onCancel != null) "Salvar interesses" else "Começar a descobrir", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            if (step == 2 && picked.size < 3) {
                Spacer(Modifier.height(8.dp))
                Text("Selecione mais ${3 - picked.size} para continuar.", color = Muted, fontSize = 12.sp)
            }
            if (step > 0) TextButton(onClick = { step-- }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Voltar", color = Muted) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FeatureRow(icon: String, title: String, text: String) {
    Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Text(icon) }
        Spacer(Modifier.width(12.dp))
        Column { Text(title, fontWeight = FontWeight.Bold, color = Ink); Text(text, color = Muted, fontSize = 13.sp, lineHeight = 19.sp) }
    }
}
@Composable
fun HomeShell(
    profile: Profile, progress: Progress, tab: Int, onTab: (Int) -> Unit,
    exploreCategory: String, onCategory: (String) -> Unit, search: String, onSearch: (String) -> Unit,
    onOpen: (Article) -> Unit, onSave: (Article) -> Unit, onOpenPremium: () -> Unit, onOpenProgress: () -> Unit, onEditInterests: () -> Unit
) {
    Scaffold(
        containerColor = Cream,
        bottomBar = {
            NavigationBar(containerColor = Paper) {
                NavigationBarItem(tab == 0, { onTab(0) }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Hoje") })
                NavigationBarItem(tab == 1, { onTab(1) }, icon = { Icon(Icons.Default.Explore, null) }, label = { Text("Explorar") })
                NavigationBarItem(tab == 2, { onTab(2) }, icon = { Icon(Icons.Default.Bookmark, null) }, label = { Text("Salvos") })
                NavigationBarItem(tab == 3, { onTab(3) }, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Perfil") })
            }
        }
    ) { padding ->
        when (tab) {
            0 -> TodayTab(profile, progress, padding, onOpen, onSave, onOpenPremium, onOpenProgress)
            1 -> ExploreTab(profile, progress, padding, exploreCategory, onCategory, search, onSearch, onOpen, onSave)
            2 -> SavedTab(profile, progress, padding, onOpen, onSave)
            3 -> ProfileTab(profile, progress, padding, onOpenPremium, onEditInterests, onOpenProgress)
        }
    }
}

@Composable
fun TodayTab(profile: Profile, progress: Progress, padding: PaddingValues, onOpen: (Article) -> Unit, onSave: (Article) -> Unit, onOpenPremium: () -> Unit, onOpenProgress: () -> Unit) {
    val today = todayKey()
    val points = if (progress.pointsDay == today) progress.dailyPoints else 0
    val hero = articleOfTheDay(profile.premium)
    val recommended = articles.filter { it.id != hero.id }
        .sortedByDescending { a -> (if (a.category in profile.interests) 2 else 0) + (if (a.id.toString() !in progress.read) 1 else 0) }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Olá, ${profile.name.ifBlank { "Explorador" }} 👋", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("Pronto para descobrir algo novo?", color = Muted)
                }
                if (PREMIUM_ENABLED && !profile.premium) {
                    Box(Modifier.clip(RoundedCornerShape(100.dp)).background(Color(0xFFFFF2D9)).clickable { onOpenPremium() }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("Premium ✨", color = Color(0xFF8A5A00), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().clickable { onOpenProgress() }, shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Purple)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Seu progresso hoje", color = Color.White.copy(.85f), fontSize = 13.sp)
                        Text("$points / 30 pontos", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { (points / 30f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Gold, trackColor = Color.White.copy(.25f))
                        Spacer(Modifier.height(8.dp))
                        Text(if (points >= 30) "Meta concluída! 🎉" else "🔥 ${progress.streak} dia(s) de sequência", color = Color.White, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(62.dp).clip(CircleShape).background(Color.White.copy(.18f)), contentAlignment = Alignment.Center) { Text("🎯", fontSize = 28.sp) }
                }
            }
        }
        item { Text("Curiosidade do dia", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink) }
        item { HeroCard(hero, profile, progress, onOpen, onSave) }
        if (PREMIUM_ENABLED && !profile.premium) {
            item {
                Card(Modifier.fillMaxWidth().clickable { onOpenPremium() }, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B3A))) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Desbloqueie o CurioMundo Premium", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Todos os temas, curiosidades ilimitadas e coleções especiais. 7 dias grátis.", color = Color(0xFFD8D5F2), fontSize = 13.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(10.dp))
                            Text("R$ 19,90/mês após o teste", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Text("🔓", fontSize = 34.sp)
                    }
                }
            }
        }
        item { Text("Para você", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink) }
        items(recommended) { a -> ArticleRow(a, profile, progress, onOpen, onSave) }
    }
}

@Composable
fun HeroCard(a: Article, profile: Profile, progress: Progress, onOpen: (Article) -> Unit, onSave: (Article) -> Unit) {
    val locked = a.premium && !profile.premium
    Card(Modifier.fillMaxWidth().clickable { onOpen(a) }, shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
        Column {
            Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.linearGradient(listOf(Color(0xFF7B5CFF), Color(0xFF2BC9B4)))), contentAlignment = Alignment.Center) {
                Text(a.emoji, fontSize = 72.sp)
                Row(Modifier.align(Alignment.TopStart).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(a.category, Color.White.copy(.22f), Color.White)
                    if (locked) Pill("Premium", Color(0xFFFFE6A8), Color(0xFF6A4500))
                }
                IconButton(onClick = { onSave(a) }, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    Icon(if (a.id.toString() in progress.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null, tint = Color.White)
                }
            }
            Column(Modifier.padding(18.dp)) {
                Text(a.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 28.sp)
                Spacer(Modifier.height(8.dp))
                Text(a.hook, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessTime, null, tint = Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("${a.minutes} min", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.width(12.dp))
                    if (a.id.toString() in progress.read) { Icon(Icons.Default.CheckCircle, null, tint = Teal, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Lido", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    Spacer(Modifier.weight(1f))
                    Text("Ler agora", color = Purple, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ArticleRow(a: Article, profile: Profile, progress: Progress, onOpen: (Article) -> Unit, onSave: (Article) -> Unit) {
    val locked = a.premium && !profile.premium
    Card(Modifier.fillMaxWidth().clickable { onOpen(a) }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(74.dp).clip(RoundedCornerShape(18.dp)).background(SoftPurple), contentAlignment = Alignment.Center) { Text(a.emoji, fontSize = 34.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.category.uppercase(), color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (locked) { Spacer(Modifier.width(8.dp)); Icon(Icons.Default.Lock, null, tint = Color(0xFFB07A00), modifier = Modifier.size(13.dp)); Spacer(Modifier.width(2.dp)); Text("Premium", color = Color(0xFFB07A00), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(4.dp))
                Text(a.title, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 20.sp)
                Spacer(Modifier.height(4.dp))
                Text("${a.minutes} min de leitura", color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = { onSave(a) }) { Icon(if (a.id.toString() in progress.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null, tint = Purple) }
        }
    }
}

@Composable fun Pill(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(100.dp)).background(bg).padding(horizontal = 10.dp, vertical = 5.dp)) { Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
}
@Composable
fun ExploreTab(profile: Profile, progress: Progress, padding: PaddingValues, category: String, onCategory: (String) -> Unit, search: String, onSearch: (String) -> Unit, onOpen: (Article) -> Unit, onSave: (Article) -> Unit) {
    val filtered = articles.filter { (category == "Todos" || it.category == category) && (search.isBlank() || it.title.contains(search, true) || it.hook.contains(search, true) || it.category.contains(search, true)) }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Explorar", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink); Text("Escolha um tema e mergulhe.", color = Muted) }
        item {
            OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Buscar curiosidades...") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, focusedBorderColor = Purple))
        }
        item { Text("Temas", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink) }
        items(topics.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t ->
                    TopicCard(
                        topic = t,
                        selected = t.name == category,
                        count = topicArticleCount(t.name),
                        read = topicReadCount(t.name, progress),
                        onClick = { onCategory(if (t.name == category) "Todos" else t.name) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (category != "Todos") {
            item {
                TextButton(onClick = { onCategory("Todos") }) { Text("Mostrar todos os temas", color = Purple, fontWeight = FontWeight.Bold) }
            }
        }
        items(filtered) { a -> ArticleRow(a, profile, progress, onOpen, onSave) }
        if (filtered.isEmpty()) item { Text("Nenhuma curiosidade encontrada.", color = Muted, modifier = Modifier.padding(12.dp)) }
    }
}

// Cartão visual de tema, estilo GenK: cor do tema, emoji grande,
// descrição, contagem de artigos e barra de progresso de leitura.
@Composable
fun TopicCard(topic: Topic, selected: Boolean, count: Int, read: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val themeColor = Color(topic.color)
    Card(modifier.clickable { onClick() }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (selected) themeColor else Paper)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(topic.emoji, fontSize = 28.sp)
                Spacer(Modifier.width(8.dp))
                Text(topic.name, fontWeight = FontWeight.Bold, color = if (selected) Color.White else Ink, fontSize = 15.sp, maxLines = 2, lineHeight = 19.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(topic.blurb, fontSize = 12.sp, color = if (selected) Color.White.copy(.9f) else Muted, lineHeight = 16.sp)
            Spacer(Modifier.height(10.dp))
            Text("$read de $count lidos", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else Purple)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (count == 0) 0f else (read.toFloat() / count).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = if (selected) Color.White else themeColor,
                trackColor = if (selected) Color.White.copy(.3f) else Color(0xFFECEAF6)
            )
        }
    }
}

@Composable
fun SavedTab(profile: Profile, progress: Progress, padding: PaddingValues, onOpen: (Article) -> Unit, onSave: (Article) -> Unit) {
    val saved = articles.filter { it.id.toString() in progress.saved }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Salvos", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink); Text("Suas curiosidades favoritas em um só lugar.", color = Muted) }
        if (saved.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔖", fontSize = 40.sp); Spacer(Modifier.height(10.dp))
                        Text("Nada salvo ainda", fontWeight = FontWeight.Bold, color = Ink)
                        Text("Toque no marcador para guardar o que quiser reler.", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        } else items(saved) { a -> ArticleRow(a, profile, progress, onOpen, onSave) }
    }
}

@Composable
fun ProfileTab(profile: Profile, progress: Progress, padding: PaddingValues, onOpenPremium: () -> Unit, onEditInterests: () -> Unit, onOpenProgress: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Perfil", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink) }
        item {
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(SoftPurple), contentAlignment = Alignment.Center) { Text(profile.name.firstOrNull()?.uppercase() ?: "C", color = Purple, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(profile.name.ifBlank { "Explorador" }, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink)
                        Text(if (!PREMIUM_ENABLED) "Acesso livre durante os testes" else if (profile.premium) "Plano Premium ativo" else "Plano gratuito", color = if (profile.premium || !PREMIUM_ENABLED) Teal else Muted, fontSize = 13.sp)
                    }
                    if (profile.premium && PREMIUM_ENABLED) Icon(Icons.Default.WorkspacePremium, null, tint = Gold)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("📚", "${progress.read.size}", "lidas", Modifier.weight(1f))
                StatBox("🔥", "${progress.streak}", "dias", Modifier.weight(1f))
                StatBox("⭐", "${progress.quizDone.size}", "quizzes", Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth().clickable(enabled = PREMIUM_ENABLED) { onOpenPremium() }, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = SoftTeal)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (!PREMIUM_ENABLED) "Acesso livre durante os testes" else if (profile.premium) "Você é Premium ✨" else "CurioMundo Premium", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(if (!PREMIUM_ENABLED) "Todos os artigos estão liberados enquanto testamos o app." else if (profile.premium) "Acesso completo liberado." else "Teste grátis de 7 dias. Planos a partir de R$ 19,90/mês.", color = Muted, fontSize = 13.sp)
                    }
                    if (!PREMIUM_ENABLED) Text("🎉", fontSize = 28.sp) else Icon(Icons.Default.ChevronRight, null, tint = Ink)
                }
            }
        }
        item { SettingsRow("🎯", "Meus interesses", profile.interests.joinToString(", ").ifBlank { "Escolher assuntos" }, onEditInterests) }
        item { SettingsRow("📈", "Meu progresso", "Pontos, sequência e conquistas", onOpenProgress) }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E8))) {
                Row(Modifier.padding(14.dp)) {
                    Text("ℹ️", modifier = Modifier.padding(end = 10.dp))
                    Text(if (PREMIUM_ENABLED) "A assinatura é processada pela Google Play e pode ser cancelada a qualquer momento na sua conta. Seu progresso de leitura fica salvo neste aparelho." else "A assinatura está desativada durante os testes. Para religar, mude PREMIUM_ENABLED para true no código. Seu progresso de leitura fica salvo neste aparelho.", color = Color(0xFF6A5200), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable fun StatBox(emoji: String, value: String, label: String, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 22.sp); Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Ink); Text(label, color = Muted, fontSize = 12.sp)
        }
    }
}
@Composable fun SettingsRow(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onClick() }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 22.sp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold, color = Ink); Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}
@Composable
fun ArticleScreen(article: Article, saved: Boolean, onBack: () -> Unit, onSave: () -> Unit, onReadDone: () -> Unit) {
    val context = LocalContext.current
    val sources = article.sources.ifEmpty { sourceHints[article.category].orEmpty() }
    Scaffold(
        containerColor = Cream,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n${article.hook}\n\nDescoberto no CurioMundo.")
                    }
                    context.startActivity(Intent.createChooser(send, "Compartilhar curiosidade"))
                }) { Icon(Icons.Default.Share, "Compartilhar", tint = Muted) }
                IconButton(onClick = onSave) { Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, if (saved) "Remover dos salvos" else "Salvar", tint = Purple) }
            }
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().background(Cream).navigationBarsPadding().padding(16.dp)) {
                Button(onClick = onReadDone, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                    Text("Li e quero fazer o quiz", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                // Cartão visual do artigo: cor do tema + ilustração (emoji)
                // + legenda. O campo visualCaption é a descrição da
                // ilustração e pode ser trocado por uma imagem real depois.
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(topicColorFor(article.category), Color(0xFF2BC9B4)))).padding(20.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(article.emoji, fontSize = 76.sp)
                        if (article.visualCaption.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(article.visualCaption, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            item {
                Pill(article.category, SoftPurple, Purple)
                Spacer(Modifier.height(10.dp))
                Text(article.title, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 36.sp)
                Spacer(Modifier.height(8.dp))
                Text(article.hook, color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.AccessTime, null, tint = Muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("${article.minutes} min de leitura", color = Muted, fontSize = 13.sp) }
            }
            items(article.sections) { s ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.heading, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Ink)
                        s.body.forEach { p -> Text(p, color = Ink, fontSize = 15.sp, lineHeight = 24.sp) }
                    }
                }
            }
            if (article.funFact.isNotBlank()) {
                item {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E8))) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Você sabia? 💡", fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 18.sp)
                            Text(article.funFact, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SoftTeal)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Para lembrar", fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 18.sp)
                        article.takeaways.forEach { t -> Row { Text("• ", color = Teal, fontWeight = FontWeight.Bold); Text(t, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
                    }
                }
            }
            if (sources.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Para ir mais longe", fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                            sources.forEach { source -> Text("• $source", color = Muted, fontSize = 13.sp, lineHeight = 19.sp) }
                            Spacer(Modifier.height(4.dp))
                            Text("Conteúdo educativo. Consulte as fontes para detalhes e atualizações.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

@Composable
fun QuizScreen(article: Article, onBack: () -> Unit, onFinish: (Int) -> Unit) {
    val questions = remember(article.id) {
        val otherTakeaways = articles.filter { it.id != article.id }.map { it.takeaways.first() }.distinct()
        val otherDetails = articles.filter { it.id != article.id }.map { it.takeaways.last() }.distinct()
        listOf(
            QuizQuestion(
                "Qual é a ideia principal desta curiosidade?",
                (listOf(article.takeaways.first()) + otherTakeaways.take(2)).distinct().shuffled(),
                article.takeaways.first()
            ),
            QuizQuestion(
                "Sobre qual tema é este conteúdo?",
                (listOf(article.category) + articles.map { it.category }.filter { it != article.category }.distinct().take(2)).shuffled(),
                article.category
            ),
            QuizQuestion(
                "Qual detalhe aparece no texto?",
                (listOf(article.takeaways.last()) + otherDetails.take(2)).distinct().shuffled(),
                article.takeaways.last()
            )
        )
    }
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<String?>(null) }
    var checked by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    val q = questions[index]
    val correct = selected == q.answer

    Scaffold(containerColor = Cream, topBar = {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
            Column(Modifier.weight(1f)) {
                Text("QUIZ DO CURIOMUNDO", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Pergunta ${index + 1} de ${questions.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
            }
            Text("$score/${questions.size}", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(20.dp)) {
            LinearProgressIndicator(progress = { (index + 1) / questions.size.toFloat() }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Purple, trackColor = Color(0xFFDCD5FF))
            Spacer(Modifier.height(24.dp))
            Text(q.prompt, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 30.sp)
            Spacer(Modifier.height(18.dp))
            q.options.forEach { opt ->
                val isSelected = selected == opt
                val isRight = checked && opt == q.answer
                val isWrong = checked && isSelected && opt != q.answer
                val background = when {
                    isRight -> Color(0xFFE4F8EF)
                    isWrong -> Color(0xFFFFE8E8)
                    isSelected -> SoftPurple
                    else -> Paper
                }
                val borderColor = when {
                    isRight -> Teal
                    isWrong -> Color(0xFFE05B5B)
                    isSelected -> Purple
                    else -> Color(0xFFE6E2F8)
                }
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        .clickable(enabled = !checked) { selected = opt },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = background),
                    border = androidx.compose.foundation.BorderStroke(if (isSelected || isRight || isWrong) 2.dp else 1.dp, borderColor)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = isSelected, onClick = { if (!checked) selected = opt })
                        Spacer(Modifier.width(8.dp))
                        Text(opt, color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                        if (isRight) Text("✓", color = Teal, fontWeight = FontWeight.Bold)
                        if (isWrong) Text("×", color = Color(0xFFE05B5B), fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (checked) {
                Card(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = if (correct) SoftTeal else Color(0xFFFFF3E0))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (correct) "Isso mesmo! 🎉" else "Quase lá!", fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text(if (correct) "Você ganhou 10 pontos." else "A resposta certa é: ${q.answer}", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (!checked) {
                        checked = true
                        if (correct) score += 1
                    } else if (index < questions.lastIndex) {
                        index++
                        selected = null
                        checked = false
                    } else {
                        onFinish(score)
                    }
                },
                enabled = selected != null,
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple)
            ) {
                Text(
                    when {
                        !checked -> "Conferir resposta"
                        index < questions.lastIndex -> "Próxima pergunta"
                        else -> "Ver resultado"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ResultScreen(article: Article, score: Int, points: Int, onProgress: () -> Unit, onHome: () -> Unit) {
    val msg = when (score) { 3 -> "Perfeito!"; 2 -> "Muito bom!"; else -> "Boa! Cada curiosidade conta." }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(SoftPurple, Cream)))
            .statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(if (score == 3) "🏆" else "✨", fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text(msg, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Você acertou $score de 3", color = Muted, fontSize = 16.sp)
        Spacer(Modifier.height(18.dp))
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (points > 0) "+$points pontos" else "Quiz concluído", color = Purple, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                Spacer(Modifier.height(4.dp))
                Text("Curiosidade: ${article.title}", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = onProgress, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("Ver meu progresso", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) { Text("Voltar para o início") }
    }
}

private data class Achievement(
    val emoji: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

private fun achievementsFor(progress: Progress, readCategories: Int): List<Achievement> = listOf(
    Achievement("🌱", "Primeiro passo", "Conclua sua primeira leitura", progress.read.isNotEmpty()),
    Achievement("📚", "Leitor curioso", "Leia 5 curiosidades", progress.read.size >= 5),
    Achievement("🧠", "Mente afiada", "Conclua 5 quizzes", progress.quizDone.size >= 5),
    Achievement("🔥", "Sequência de 3", "Mantenha 3 dias seguidos", progress.streak >= 3),
    Achievement("🏆", "Sequência de 7", "Mantenha 7 dias seguidos", progress.streak >= 7),
    Achievement("🧭", "Explorador", "Leia sobre 3 temas diferentes", readCategories >= 3),
    Achievement("🔖", "Colecionador", "Salve 3 curiosidades", progress.saved.size >= 3),
    Achievement("💎", "Mestre do CurioMundo", "Leia 12 curiosidades", progress.read.size >= 12)
)

@Composable
fun ProgressScreen(
    progress: Progress,
    isPremium: Boolean,
    interests: Set<String>,
    onBack: () -> Unit,
    onOpen: (Article) -> Unit,
    onSave: (Article) -> Unit,
    onOpenPremium: () -> Unit
) {
    val today = todayKey()
    val points = if (progress.pointsDay == today) progress.dailyPoints else 0
    val readCategories = articles.filter { it.id.toString() in progress.read }.map { it.category }.distinct().size
    val achievements = achievementsFor(progress, readCategories)
    val unlocked = achievements.count { it.unlocked }
    val nextUp = articles.filter { it.id.toString() !in progress.read }
        .sortedByDescending { it.category in interests }
        .take(3)

    LazyColumn(
        Modifier.fillMaxSize().background(Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                Column(Modifier.weight(1f)) {
                    Text("Seu progresso", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Cada dia conta.", color = Muted, fontSize = 13.sp)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Purple)) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Meta de hoje", color = Color.White.copy(.85f), fontSize = 13.sp)
                            Text("$points de 30 pontos", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(.18f)), contentAlignment = Alignment.Center) {
                            Text(if (points >= 30) "🏆" else "🎯", fontSize = 26.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (points / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                        color = Gold,
                        trackColor = Color.White.copy(.25f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (points >= 30) "Meta concluída! Volte amanhã para manter a sequência."
                        else "Leia uma curiosidade e faça o quiz para somar pontos.",
                        color = Color.White.copy(.9f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Últimos 7 dias", fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lastSevenDays(progress).forEach { day ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.label, color = if (day.today) Purple else Muted, fontSize = 11.sp, fontWeight = if (day.today) FontWeight.Bold else FontWeight.Normal)
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape)
                                        .background(if (day.active) Teal else Color(0xFFF0EEF8)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (day.active) "✓" else "", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("🔥 Sequência atual: ${progress.streak} dia(s)", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("📚", "${progress.read.size}", "lidas", Modifier.weight(1f))
                StatBox("⭐", "${progress.quizDone.size}", "quizzes", Modifier.weight(1f))
                StatBox("🔖", "${progress.saved.size}", "salvas", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Conquistas", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink, modifier = Modifier.weight(1f))
                Text("$unlocked de ${achievements.size}", color = Muted, fontSize = 13.sp)
            }
        }
        items(achievements.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { achievement -> AchievementCard(achievement, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (PREMIUM_ENABLED && !isPremium) {
            item {
                Card(Modifier.fillMaxWidth().clickable { onOpenPremium() }, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B3A))) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Vá além no CurioMundo", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Text("Desbloqueie todas as curiosidades e coleções especiais.", color = Color(0xFFD8D5F2), fontSize = 13.sp, lineHeight = 19.sp)
                        }
                        Icon(Icons.Default.WorkspacePremium, null, tint = Gold)
                    }
                }
            }
        }
        if (nextUp.isNotEmpty()) {
            item { Text("Continue aprendendo", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ink) }
            items(nextUp) { article ->
                ArticleRow(
                    a = article,
                    profile = Profile(name = "", interests = interests, premium = isPremium, onboardingDone = true),
                    progress = progress,
                    onOpen = onOpen,
                    onSave = onSave
                )
            }
        }
    }
}

@Composable
private fun AchievementCard(achievement: Achievement, modifier: Modifier) {
    Card(
        modifier.heightIn(min = 142.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (achievement.unlocked) Paper else Color(0xFFF2F0F9))
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(if (achievement.unlocked) SoftTeal else Color(0xFFE5E2EF)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (achievement.unlocked) achievement.emoji else "🔒", fontSize = 19.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(achievement.title, fontWeight = FontWeight.Bold, color = if (achievement.unlocked) Ink else Muted, fontSize = 13.sp, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            Text(achievement.description, color = Muted, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2)
        }
    }
}

@Composable
fun PremiumScreen(
    isPremium: Boolean,
    products: List<PremiumProduct>,
    billingReady: Boolean,
    status: String?,
    pendingTitle: String?,
    onPurchase: (PremiumPlan) -> Unit,
    onRestore: () -> Unit,
    onRefresh: () -> Unit,
    onManage: () -> Unit,
    onDemoUnlock: () -> Unit,
    onClose: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var selectedPlan by remember { mutableStateOf(PremiumPlan.ANNUAL) }
    var legalDoc by remember { mutableStateOf<String?>(null) }
    val selectedProduct = products.firstOrNull { it.plan == selectedPlan }
    val debugBuild = BuildConfig.DEBUG
    val displayPrice = selectedProduct?.price ?: if (debugBuild) selectedPlan.fallbackPrice else "—"
    val hasTrial = selectedProduct?.trialDays != null

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    if (isPremium) {
        Column(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E1B3A), Purple, Color(0xFF2BC9B4))))
                .statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Fechar", tint = Color.White) }
            }
            Box(Modifier.size(92.dp).clip(CircleShape).background(Color.White.copy(.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.WorkspacePremium, null, tint = Gold, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("Você é Premium ✨", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Todas as curiosidades, temas e coleções estão liberados.", color = Color.White.copy(.88f), fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
            if (pendingTitle != null) {
                Spacer(Modifier.height(18.dp))
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(.14f))) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Você estava lendo", color = Color.White.copy(.7f), fontSize = 11.sp)
                        Text(pendingTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 19.sp)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PurpleDark)) {
                Text(if (pendingTitle != null) "Continuar lendo" else "Explorar curiosidades", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onManage) { Text("Gerenciar assinatura na Google Play", color = Color.White.copy(.9f)) }
        }
        return
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF7F5FF), Color(0xFFEAFBF8), Cream)))
            .statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Fechar", tint = Muted) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Purple), contentAlignment = Alignment.Center) {
                Text("C", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("CURIO MUNDO PREMIUM", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                Text("Um mundo inteiro para descobrir.", color = Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("O mundo inteiro,\nsem limites.", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 41.sp)
        Spacer(Modifier.height(10.dp))
        Text("Leia todas as curiosidades, avance nos temas e guarde suas descobertas favoritas.", color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(20.dp))
        PremiumBenefit("🔓", "Todas as curiosidades", "Acesso completo ao catálogo e às coleções especiais.")
        PremiumBenefit("🧠", "Aprendizado sem pausa", "Novos conteúdos e quizzes para manter o hábito.")
        PremiumBenefit("🔖", "Sua biblioteca", "Salve histórias para reler quando quiser.")
        PremiumBenefit("🚫", "Sem anúncios", "Uma experiência limpa, feita para concentração.")
        Spacer(Modifier.height(20.dp))
        PremiumPlan.entries.forEach { plan ->
            val product = products.firstOrNull { it.plan == plan }
            val price = product?.price ?: if (debugBuild) plan.fallbackPrice else "—"
            val selected = plan == selectedPlan
            Card(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable { selectedPlan = plan },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (selected) SoftPurple else Paper),
                border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Purple else Color(0xFFE6E2F8))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = { selectedPlan = plan })
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.title, fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 17.sp)
                            if (plan.badge != null) {
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.clip(RoundedCornerShape(100.dp)).background(Gold.copy(.35f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                    Text(plan.badge, color = Color(0xFF6A4500), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                        Text(plan.description, color = Muted, fontSize = 12.sp)
                        if (product?.trialDays != null) {
                            Text("Teste grátis de ${product.trialDays} dias", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(price, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(plan.periodLabel, color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        if (status != null) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("ℹ️", modifier = Modifier.padding(end = 8.dp))
                    Text(status, color = Color(0xFF6A5200), fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Button(
            onClick = {
                if (selectedProduct != null) onPurchase(selectedPlan) else onRefresh()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            Text(
                when {
                    selectedProduct == null && !billingReady -> "Conectando à Google Play…"
                    selectedProduct == null -> "Carregar planos novamente"
                    hasTrial -> "Começar teste grátis"
                    else -> "Assinar por $displayPrice${selectedPlan.periodLabel}"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Renova automaticamente. Cancele quando quiser na Google Play. O teste grátis é válido apenas para novos assinantes elegíveis.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = onRestore) { Text("Restaurar compra", color = Purple, fontSize = 12.sp) }
            TextButton(onClick = { legalDoc = "terms" }) { Text("Termos", color = Muted, fontSize = 12.sp) }
            TextButton(onClick = { legalDoc = "privacy" }) { Text("Privacidade", color = Muted, fontSize = 12.sp) }
        }
        if (debugBuild) {
            TextButton(onClick = onDemoUnlock, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Ativar Premium (modo teste)", color = Muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
    }

    legalDoc?.let { doc ->
        val terms = doc == "terms"
        AlertDialog(
            onDismissRequest = { legalDoc = null },
            title = { Text(if (terms) "Termos de uso" else "Política de privacidade", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (terms) {
                        "A assinatura é cobrada pela Google Play e renova automaticamente ao fim de cada período. " +
                            "O teste grátis de 7 dias é válido apenas para novos assinantes elegíveis. " +
                            "Cancele quando quiser em Google Play → Pagamentos e assinaturas. " +
                            "O acesso premium permanece até o fim do período já pago."
                    } else {
                        "Nesta versão, nome, interesses, leituras, favoritos, pontos e sequência ficam somente no seu aparelho. " +
                            "Não usamos anúncios, rastreadores ou contas online. " +
                            "As compras são processadas pela Google Play, que trata os dados de pagamento conforme a política do Google."
                    },
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = { TextButton(onClick = { legalDoc = null }) { Text("Entendi") } },
            dismissButton = {
                TextButton(onClick = {
                    openUrl(if (terms) TERMS_URL else PRIVACY_URL)
                }) { Text("Ler completo") }
            }
        )
    }
}

@Composable
private fun PremiumBenefit(emoji: String, title: String, description: String) {
    Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Paper), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 18.sp) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
            Text(description, color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
