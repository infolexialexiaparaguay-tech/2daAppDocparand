package com.example.data.model

data class LegalSectionBlock(
    val heading: String,
    val body: String
)

data class LegalFrameworkTab(
    val id: String,
    val tabLabel: String,
    val title: String,
    val blocks: List<LegalSectionBlock>
)

object LegalFrameworkContent {
    const val DOCUMENT_TITLE = "MARCO LEGAL INTEGRAL — LexIAParaguay"
    const val DOCUMENT_SUBTITLE =
        "Política de Privacidad, Aviso Legal de Inteligencia Artificial y Términos y Condiciones de Uso"
    const val VERSION_CODE = "2026-12-03"
    const val LAST_UPDATED = "Última actualización: 3 de diciembre de 2026"

    const val HOLDER_NAME = "Abg. Cristhian Paranderi"
    const val HOLDER_CI = "4.556.546"
    const val HOLDER_RUC = "4556546-5"
    const val HOLDER_ADDRESS = "Félix Trujillo, Barrio Zeballos Cué, Asunción, República del Paraguay"
    const val HOLDER_PHONE_DISPLAY = "+595 983 649 896"
    const val HOLDER_WHATSAPP_URL = "https://wa.me/595983649896"
    const val HOLDER_EMAIL = "abgparanderi1@gmail.com"
    const val DOMAIN_URL = "https://www.lexiapy.com"

    // V. TEXTOS CORTOS PARA INTERFAZ DE LA APP
    const val CHECKBOX_CONSENT_TEXT =
        "He leído y acepto la Política de Privacidad, el Aviso Legal de IA y los Términos y Condiciones de Uso de LexIAParaguay."

    const val CHAT_DISCLAIMER_TEXT =
        "Aviso de IA: LexIAParaguay utiliza inteligencia artificial y puede cometer errores o citar normativa desactualizada. Sus respuestas son orientativas, no constituyen asesoramiento legal y requieren verificación obligatoria por un abogado matriculado. No ingrese datos sensibles sin anonimizar."

    val tabs: List<LegalFrameworkTab> = listOf(
        LegalFrameworkTab(
            id = "I",
            tabLabel = "I. Titular",
            title = "I. IDENTIFICACIÓN DEL TITULAR Y RESPONSABLE",
            blocks = listOf(
                LegalSectionBlock(
                    heading = "Titularidad de la aplicación móvil y plataforma",
                    body = "La aplicación móvil Android Lex IA Paraguay y la plataforma vinculada a www.lexiapy.com son titularidad y responsabilidad de:\n\n" +
                        "• Titular / Responsable: $HOLDER_NAME\n" +
                        "• Cédula de Identidad Civil (C.I.): $HOLDER_CI\n" +
                        "• RUC: $HOLDER_RUC\n" +
                        "• Domicilio: $HOLDER_ADDRESS\n" +
                        "• Teléfono / WhatsApp: $HOLDER_PHONE_DISPLAY\n" +
                        "• Correo electrónico de contacto: $HOLDER_EMAIL"
                ),
                LegalSectionBlock(
                    heading = "Aceptación plena de este Marco Legal",
                    body = "El acceso, inicio de sesión con Google o utilización de LexIAParaguay atribuye la condición de Usuario e implica la lectura, comprensión y aceptación plena y sin reservas de todas las disposiciones contenidas en el presente documento. Si el Usuario no estuviera de acuerdo con alguno de estos términos, deberá abstenerse de acceder o utilizar la aplicación."
                )
            )
        ),
        LegalFrameworkTab(
            id = "II",
            tabLabel = "II. Privacidad",
            title = "II. POLÍTICA DE PRIVACIDAD Y PROTECCIÓN DE DATOS",
            blocks = listOf(
                LegalSectionBlock(
                    heading = "1. Objeto y Alcance",
                    body = "La presente Política de Privacidad regula la recopilación, el almacenamiento, el uso, el procesamiento y la protección de los datos personales e información ingresada por los usuarios (profesionales del derecho, escribanos, estudiantes de derecho y operadores jurídicos) al utilizar los servicios de asistencia jurídica mediante inteligencia artificial de la aplicación LexIAParaguay (en adelante, la \"Plataforma\")."
                ),
                LegalSectionBlock(
                    heading = "2. Datos que Recopilamos en la Aplicación Android",
                    body = "Para la prestación de los servicios de LegalTech en Android, LexIAParaguay puede recopilar y tratar las siguientes categorías de datos:\n" +
                        "a) Datos de cuenta e identidad: Nombre completo, dirección de correo electrónico verificada mediante Google Sign-In (Jetpack Credential Manager y Firebase Authentication), rol profesional seleccionado en la aplicación (Abogado Litigante, Litigante o Director de Estudio), plan elegido y datos de facturación cuando aplique (Nombre/Razón Social, RUC o Cédula de Identidad). LexIAParaguay no almacena contraseñas de usuario en texto plano.\n" +
                        "b) Datos técnicos, de integridad y preferencias locales: Identificador único de usuario (UID), estado de conectividad de red, token de integridad de Firebase App Check y preferencias de interfaz guardadas localmente mediante Android Jetpack DataStore (tema claro/oscuro, consentimiento legal, preferencia de recordatorios y bloqueo biométrico). La autenticación biométrica (huella o PIN del dispositivo mediante Android BiometricPrompt) se verifica exclusivamente en el enclave seguro de su teléfono; el Responsable nunca accede a sus datos biométricos.\n" +
                        "c) Consultas, historial, audio en vivo y registros jurídicos cargados por el Usuario: Consultas enviadas a Chat Lexia, audios transmitidos únicamente cuando el Usuario activa voluntariamente el modo de voz en vivo (previo permiso del micrófono RECORD_AUDIO), carátulas o referencias de expedientes judiciales, cálculos de honorarios (Ley N.° 1376/88), liquidaciones laborales (Ley N.° 213/93) y alertas procesales sincronizadas en Cloud Firestore con caché local sin conexión."
                ),
                LegalSectionBlock(
                    heading = "3. Permisos del Dispositivo (Principio de Mínimo Privilegio)",
                    body = "• Red e Internet (INTERNET / ACCESS_NETWORK_STATE): Sincronización en tiempo real con Firebase, consultas a Gemini AI y enlaces a portales oficiales (.gov.py).\n" +
                        "• Micrófono (RECORD_AUDIO — opcional en tiempo de ejecución): Se solicita únicamente al pulsar el botón de conversación de voz en vivo con Lexia.\n" +
                        "• Notificaciones (POST_NOTIFICATIONS — opcional en Android 13+): Emisión de recordatorios locales sobre plazos procesales y alertas registradas por el Usuario.\n" +
                        "• Exportación PDF y CSV sin permisos invasivos: Los reportes PDF y CSV se generan en el directorio privado de la aplicación y se comparten de forma segura a través de Android FileProvider."
                ),
                LegalSectionBlock(
                    heading = "4. Secreto Profesional y Confidencialidad Jurídica",
                    body = "• Propiedad de los datos: El Usuario conserva en todo momento la titularidad y propiedad intelectual exclusiva sobre los expedientes, hechos, cálculos y textos que ingresa en la Plataforma, así como sobre los borradores generados a partir de ellos.\n" +
                        "• Confidencialidad y no entrenamiento público: Los textos, expedientes y consultas privadas ingresadas por el Usuario no serán utilizados para entrenar modelos públicos de inteligencia artificial ni serán divulgados o comercializados a terceros.\n" +
                        "• Deber de anonimización (Ley N.° 7593/2025): En cumplimiento del secreto profesional y las normas procesales vigentes, el Usuario se compromete a anonimizar o suprimir datos personales identificatorios (C.I., RUC, correos, teléfonos), datos sensibles (salud, filiación, antecedentes penales, situación de niños, niñas y adolescentes) o secretos comerciales antes de consultar la IA. La app provee además el Módulo 12 de anonimización local previa."
                ),
                LegalSectionBlock(
                    heading = "5. Uso de Inteligencia Artificial (Firebase AI Logic y Gemini)",
                    body = "LexIAParaguay integra modelos de lenguaje de gran escala (LLM) mediante Firebase AI Logic (modos Estándar, Búsqueda con fuentes oficiales, Razonamiento Profundo, Baja Latencia y Voz en Vivo):\n" +
                        "• Naturaleza probabilística: Las respuestas se generan de manera automatizada mediante algoritmos estadísticos a partir de las instrucciones (prompts) suministradas por el Usuario.\n" +
                        "• Flujo cifrado: Las consultas se transmiten bajo cifrado TLS hacia la infraestructura de Google Cloud / Firebase AI Logic únicamente para devolver la respuesta solicitada.\n" +
                        "• Supervisión humana obligatoria: LexIAParaguay no adopta decisiones automatizadas con efectos jurídicos ni sustituye el criterio ni la firma del profesional del derecho."
                ),
                LegalSectionBlock(
                    heading = "6. Finalidad, Base Legal e Infraestructura en la Nube",
                    body = "• Finalidad: Proveer la asistencia jurídica, sincronizar expedientes y cálculos entre dispositivos con soporte sin conexión, emitir notificaciones operativas, gestionar suscripciones y comprobantes DNIT, y resguardar la seguridad contra accesos indebidos.\n" +
                        "• Base legal: Consentimiento libre, expreso e informado otorgado en la casilla de aceptación de la app; ejecución de la relación de servicio digital; y cumplimiento de los Arts. 33 y 135 de la Constitución Nacional (intimidad y Hábeas Data), la Ley N.° 6534/2020 y la Ley N.° 7593/2025 en lo pertinente.\n" +
                        "• Proveedores y transferencia internacional: La Plataforma opera sobre infraestructura de Google LLC / Firebase (Authentication, Cloud Firestore con reglas Zero-Trust de aislamiento estricto por UID, Firebase App Check y Firebase AI Logic). Al usar la aplicación, el Usuario autoriza el procesamiento técnico en dichos servidores bajo estándares internacionales de cifrado y confidencialidad.\n" +
                        "• Almacenamiento local y ausencia de rastreadores publicitarios: La app no utiliza cookies publicitarias ni rastreadores comerciales de terceros; utiliza únicamente Android DataStore y la caché cifrada de Firestore para mantener su sesión, preferencias de tema y acceso sin conexión."
                ),
                LegalSectionBlock(
                    heading = "7. Conservación, Seguridad y Derechos ARCO / Hábeas Data",
                    body = "Los datos se conservarán mientras la cuenta permanezca activa y durante los plazos exigidos por las normas legales y tributarias del Paraguay. Se aplican cifrado HTTPS/TLS, aislamiento estricto por UID en Firestore y validación de integridad App Check.\n\n" +
                        "El Usuario puede ejercer sus derechos de Acceso, Rectificación, Cancelación/Supresión y Oposición (ARCO) directamente exportando su información en PDF/CSV o eliminando sus expedientes, cálculos, alertas e historial de chat desde la app, o bien enviando una solicitud a $HOLDER_EMAIL o por WhatsApp al $HOLDER_PHONE_DISPLAY (adjuntando nombre completo, número de C.I. y detalle de la petición). Respuesta dentro de un plazo máximo de diez (10) días hábiles."
                )
            )
        ),
        LegalFrameworkTab(
            id = "III",
            tabLabel = "III. Aviso IA",
            title = "III. AVISO LEGAL Y DESCARGO DE RESPONSABILIDAD DE IA",
            blocks = listOf(
                LegalSectionBlock(
                    heading = "1. Carácter Referencial (No Constituye Asesoramiento Legal)",
                    body = "LexIAParaguay es una herramienta tecnológica de apoyo diseñada exclusivamente para asistir a profesionales y estudiantes del derecho en la República del Paraguay. Las respuestas, borradores de escritos judiciales, contratos, cálculos orientativos, análisis o resúmenes generados por la inteligencia artificial tienen carácter estrictamente orientativo y de productividad. En ningún caso constituyen asesoramiento jurídico profesional ni establecen una relación abogado-cliente entre el $HOLDER_NAME y el Usuario o terceros."
                ),
                LegalSectionBlock(
                    heading = "2. Riesgo de Imprecisiones (\"Alucinaciones\")",
                    body = "Los sistemas de inteligencia artificial generativa operan mediante modelos probabilísticos y pueden producir información incompleta, desactualizada, interpretaciones erróneas o citas normativas y jurisprudenciales inexistentes o derogadas."
                ),
                LegalSectionBlock(
                    heading = "3. Obligación Inexcusable de Verificación Profesional",
                    body = "El abogado usuario es el único y exclusivo responsable de contrastar con fuentes oficiales (BACN — Leyes Paraguayas, Gaceta Oficial, Poder Judicial, Acordadas y CSJ Jurisprudencia integradas en la app) la vigencia de las normas citadas, la exactitud de los cálculos arancelarios o laborales y la idoneidad técnica de cualquier escrito antes de presentarlo ante órganos jurisdiccionales, administrativos o clientes."
                ),
                LegalSectionBlock(
                    heading = "4. Exención de Responsabilidad",
                    body = "El Titular de LexIAParaguay no asume responsabilidad alguna por daños directos o indirectos, pérdida de plazos procesales, caducidad de instancia, rechazo de presentaciones judiciales o perjuicios profesionales derivados del uso o la confianza depositada en los resultados generados por la inteligencia artificial o calculadoras orientativas sin la debida auditoría y validación humana."
                )
            )
        ),
        LegalFrameworkTab(
            id = "IV",
            tabLabel = "IV. Términos",
            title = "IV. TÉRMINOS Y CONDICIONES DE USO",
            blocks = listOf(
                LegalSectionBlock(
                    heading = "1. Elegibilidad y Cuenta de Usuario",
                    body = "La Plataforma está dirigida a abogados matriculados, escribanos, procuradores, docentes y estudiantes de derecho mayores de edad con capacidad legal para contratar conforme al Código Civil Paraguayo. El Usuario se compromete a suministrar datos veraces en su registro mediante cuenta Google y a resguardar la seguridad de su dispositivo (recomendándose activar el bloqueo biométrico integrado en la app), siendo responsable por toda actividad realizada desde su sesión."
                ),
                LegalSectionBlock(
                    heading = "2. Reglas de Uso y Conductas Prohibidas",
                    body = "El Usuario se obliga a utilizar LexIAParaguay conforme a la ley y a las normas de ética profesional de la abogacía paraguaya. Queda prohibido:\n" +
                        "a) Utilizar la Plataforma para fines ilícitos, fraudulentos o contrarios al orden público.\n" +
                        "b) Cargar expedientes reservados o datos personales sensibles sin anonimización previa.\n" +
                        "c) Descompilar, realizar ingeniería inversa, extraer el código fuente, automatizar consultas masivas (scraping) o vulnerar los sistemas de seguridad y App Check de la Plataforma.\n" +
                        "d) Compartir, revender o sublicenciar cuentas personales a terceros no autorizados.\n" +
                        "e) Atribuir autoría intelectual al Titular de LexIAParaguay sobre escritos presentados en sede judicial o administrativa.\n" +
                        "El incumplimiento facultará al Titular a suspender o cancelar definitivamente la cuenta del Usuario sin derecho a reembolso."
                ),
                LegalSectionBlock(
                    heading = "3. Limitación General de Responsabilidad",
                    body = "En la máxima medida permitida por la legislación paraguaya, el $HOLDER_NAME no será responsable por pérdidas económicas, lucro cesante, sanciones procesales, resultados adversos en litigios o reclamos de terceros originados en errores de la IA, fallas de conectividad del Usuario o interrupciones imputables a proveedores externos de nube e infraestructura tecnológica (incluyendo Google Cloud, Firebase y proveedores de modelos de IA)."
                ),
                LegalSectionBlock(
                    heading = "4. Propiedad Intelectual",
                    body = "• De la Plataforma: Todos los derechos de propiedad intelectual e industrial sobre la marca LexIAParaguay, su diseño, interfaz, estructura, flujos de trabajo y contenidos propios pertenecen exclusivamente al $HOLDER_NAME, bajo la protección de la Ley N.° 1328/98 de Derecho de Autor y Derechos Conexos.\n" +
                        "• Del Contenido del Usuario: El Usuario conserva la propiedad intelectual exclusiva sobre los textos que ingresa y el derecho de utilizar, editar y explotar libremente los borradores generados a partir de sus instrucciones."
                ),
                LegalSectionBlock(
                    heading = "5. Planes, Suscripciones y Facturación (DNIT)",
                    body = "LexIAParaguay podrá ofrecer modalidades gratuitas con límites de uso y planes pagos cuyas tarifas en Guaraníes (IVA incluido) y condiciones se detallan dentro de la Plataforma. Por los servicios pagos contratados se emitirá factura legal conforme a las normativas de la Dirección Nacional de Ingresos Tributarios (DNIT) con los datos fiscales suministrados por el Usuario. El Usuario podrá cancelar la renovación antes del inicio del siguiente período; los pagos ya procesados por períodos en curso no son reembolsables, salvo falla técnica grave imputable exclusivamente al Titular."
                ),
                LegalSectionBlock(
                    heading = "6. Disponibilidad, Modificaciones y Jurisdicción",
                    body = "El Titular realizará esfuerzos razonables para mantener la continuidad del servicio y se reserva el derecho de actualizar este Marco Legal en cualquier momento, entrando en vigor las modificaciones desde su publicación en la Plataforma.\n\n" +
                        "El presente documento se rige e interpreta de conformidad con las leyes de la República del Paraguay. Para cualquier controversia derivada de su interpretación, validez o ejecución, las partes se someten expresamente a la jurisdicción y competencia de los Juzgados y Tribunales ordinarios de la ciudad de Asunción, Capital de la República del Paraguay, con renuncia expresa a cualquier otro fuero o jurisdicción."
                )
            )
        )
    )
}
