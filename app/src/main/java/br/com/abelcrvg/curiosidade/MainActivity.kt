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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
private val SoftPurple = Color(0xFFEDE8FF)
private val SoftTeal = Color(0xFFE2F8F4)
data class Topic(val name: String, val emoji: String, val blurb: String)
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
    val pool = if (premium) articles else articles.filter { !it.premium }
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
    "Mistérios" to listOf("Smithsonian Magazine", "NASA")
)

private val topics = listOf(
    Topic("Espaço", "🪐", "Planetas, estrelas e mistérios cósmicos"),
    Topic("Ciência", "🔬", "Como o mundo funciona"),
    Topic("História", "🏛️", "Fatos que mudaram a humanidade"),
    Topic("Natureza", "🌿", "Animais, plantas e ecossistemas"),
    Topic("Corpo humano", "🧠", "A máquina mais incrível que existe"),
    Topic("Tecnologia", "🤖", "Invenções e o futuro"),
    Topic("Mundo", "🌍", "Lugares, culturas e países"),
    Topic("Oceanos", "🌊", "O lado profundo do planeta"),
    Topic("Mente", "💡", "Psicologia e comportamento"),
    Topic("Mistérios", "✨", "Perguntas que intrigam")
)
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
        sources = listOf("BBC Travel", "The Guardian — Pontevedra"))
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
                premiumEntitlement = billingEntitlement || demoPremium,
                entitlementKnown = entitlementKnown || demoPremium,
                products = products,
                billingReady = billingReady,
                billingStatus = billingStatus,
                onPurchase = { billing.purchase(this, it) },
                onRestore = { billing.restore() },
                onRefreshProducts = { billing.refreshProducts() },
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
                if (!profile.premium) {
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
        if (!profile.premium) {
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
    val cats = listOf("Todos") + articles.map { it.category }.distinct()
    val filtered = articles.filter { (category == "Todos" || it.category == category) && (search.isBlank() || it.title.contains(search, true) || it.hook.contains(search, true) || it.category.contains(search, true)) }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Explorar", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Ink); Text("Escolha um tema e mergulhe.", color = Muted) }
        item {
            OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Buscar curiosidades...") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, focusedBorderColor = Purple))
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { c -> FilterChip(selected = c == category, onClick = { onCategory(c) }, label = { Text(c) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Purple, selectedLabelColor = Color.White)) }
            }
        }
        items(filtered) { a -> ArticleRow(a, profile, progress, onOpen, onSave) }
        if (filtered.isEmpty()) item { Text("Nenhuma curiosidade encontrada.", color = Muted, modifier = Modifier.padding(12.dp)) }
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
                        Text(if (profile.premium) "Plano Premium ativo" else "Plano gratuito", color = if (profile.premium) Teal else Muted, fontSize = 13.sp)
                    }
                    if (profile.premium) Icon(Icons.Default.WorkspacePremium, null, tint = Gold)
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
            Card(Modifier.fillMaxWidth().clickable { onOpenPremium() }, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = if (profile.premium) SoftTeal else Color(0xFF1E1B3A))) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (profile.premium) "Você é Premium ✨" else "CurioMundo Premium", color = if (profile.premium) Ink else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(if (profile.premium) "Acesso completo liberado." else "Teste grátis de 7 dias. Planos a partir de R$ 19,90/mês.", color = if (profile.premium) Muted else Color(0xFFD8D5F2), fontSize = 13.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = if (profile.premium) Ink else Color.White)
                }
            }
        }
        item { SettingsRow("🎯", "Meus interesses", profile.interests.joinToString(", ").ifBlank { "Escolher assuntos" }, onEditInterests) }
        item { SettingsRow("📈", "Meu progresso", "Pontos, sequência e conquistas", onOpenProgress) }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E8))) {
                Row(Modifier.padding(14.dp)) {
                    Text("ℹ️", modifier = Modifier.padding(end = 10.dp))
                    Text("A assinatura é processada pela Google Play e pode ser cancelada a qualquer momento na sua conta. Seu progresso de leitura fica salvo neste aparelho.", color = Color(0xFF6A5200), fontSize = 12.sp, lineHeight = 18.sp)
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
                Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF7B5CFF), Color(0xFF2BC9B4)))), contentAlignment = Alignment.Center) {
                    Text(article.emoji, fontSize = 76.sp)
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
        if (!isPremium) {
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
