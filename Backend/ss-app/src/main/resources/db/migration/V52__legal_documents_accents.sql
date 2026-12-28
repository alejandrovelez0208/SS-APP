-- HU-11: version con tildes de los documentos legales. Se separa de V47 para no
-- cambiar el checksum de una migracion ya aplicada en bases existentes.
UPDATE legal_document
SET title = 'Términos y condiciones del anunciante',
    version = '2026-12-28',
    active = TRUE,
    updated_at = CURRENT_TIMESTAMP,
    body = 'Estos términos regulan el uso de la plataforma SweetScort por parte de anunciantes independientes, agencias y miembros. Al crear una cuenta declaras que eres mayor de edad, que la información que registras es veraz y que cuentas con facultades para aceptar estos términos.

## Naturaleza del servicio
SweetScort es un directorio de anuncios y perfiles de acompañamiento para personas adultas. La plataforma presta servicios de publicación, verificación, moderación y contacto; no organiza, intermedia ni participa en los encuentros entre usuarios. Cada anunciante es responsable del contenido, la veracidad de su perfil y del cumplimiento de las normas aplicables.

## Reglas de contenido y conducta
Está prohibido publicar contenido de menores de edad, contenido que promueva trata de personas, explotación sexual, violencia, acoso, suplantación, estafa, contenido no consentido o material que infrinja derechos de terceros. Las fotos deben corresponder a la persona del perfil y contar con autorización para su publicación. SweetScort puede moderar, rechazar, ocultar, pausar o retirar perfiles y anuncios que incumplan estos términos, sin perjuicio de las acciones legales procedentes.

## Planes, créditos, pagos y garantía
Los planes, créditos, boosts y precios vigentes se muestran en la plataforma y pueden actualizarse por SweetScort. Los pagos manuales se acreditan una vez verificados por la administración; el anunciante debe aportar un comprobante válido. Los créditos no utilizados no son reembolsables en dinero salvo obligación legal. La garantía de contactos, cuando esté habilitada, se aplica conforme a las condiciones publicadas: si un perfil cumple los requisitos y recibe menos clics de contacto válidos que el mínimo configurado dentro del periodo indicado, se acreditan los créditos de garantía correspondientes. Los clics internos, repetidos o fraudulentos no cuentan para la garantía.

## Verificación de edad e identidad
La validación de edad y la verificación de identidad se apoyan en proveedores externos. El sello de edad verificado puede obtenerse mediante estimación de edad o verificación documental según el flujo disponible. El sello de identidad verificada exige documento, prueba de vida y coincidencia facial. SweetScort no almacena copias de documentos de identidad ni selfies; solo conserva el resultado, la fecha y la referencia de la verificación.

## Cuenta, seguridad y baja
El anunciante es responsable de mantener la confidencialidad de sus credenciales y de notificar cualquier uso no autorizado. SweetScort puede suspender o cerrar cuentas por incumplimiento, fraude o riesgo para la comunidad. El anunciante puede solicitar la baja o eliminación de su cuenta y datos a través de los canales de soporte, sin perjuicio de conservar la información exigida por ley o para defensa de reclamaciones.

## Limitación de responsabilidad
SweetScort no garantiza la exactitud de la información suministrada por los anunciantes ni la disponibilidad ininterrumpida del servicio. En la medida permitida por la ley, la responsabilidad de SweetScort se limita al valor de los servicios adquiridos en los últimos tres meses.

## Ley aplicable y contacto
Estos términos se rigen por las leyes de la República de Colombia. Para consultas, reclamaciones o soporte, escribe a los canales de atención publicados en el sitio, incluido el WhatsApp de soporte configurado por SweetScort. La versión vigente y su fecha de actualización aparecen en la parte superior de este documento.'
WHERE slug = 'terms';

UPDATE legal_document
SET title = 'Política de tratamiento de datos personales',
    version = '2026-12-28',
    active = TRUE,
    updated_at = CURRENT_TIMESTAMP,
    body = 'En cumplimiento de la Ley 1581 de 2012 y del Decreto 1377 de 2013, SweetScort informa cómo se tratan los datos personales de anunciantes, miembros y visitantes.

## Responsable del tratamiento
El responsable del tratamiento es el titular del negocio que opera bajo la marca SweetScort. El canal de atención para ejercer derechos y presentar consultas o reclamaciones es el WhatsApp de soporte y los demás canales de contacto publicados en el sitio.

## Datos que tratamos y finalidades
Para cuentas de anunciantes independientes y agencias tratamos usuario de cuenta, correo electrónico, teléfono, datos del perfil público, fotos, contenido del anuncio y registros de verificación. Las finalidades son crear y administrar la cuenta, mostrar el perfil y los anuncios, gestionar pagos, créditos y boosts, moderar contenido, prevenir fraude, medir vistas y clics de contacto y atender soporte.

Para cuentas de miembros tratamos usuario, correo electrónico, identidad y preferencias, únicamente para crear la cuenta, personalizar la experiencia y gestionar la seguridad y soporte.

## Aviso para visitantes
Los visitantes pueden consultar el directorio sin registrarse ni entregar datos personales. Para medir el rendimiento de los anuncios registramos eventos anónimos de vista, apertura de galería y clic de contacto usando un hash irreversible de la dirección IP y del identificador del navegador (user agent), junto con la fecha del evento. No guardamos la IP en claro ni solicitamos nombre, teléfono o correo a los visitantes. Los eventos internos de administración, vista previa y la cuenta dueña del anuncio se excluyen de las métricas.

## Datos sensibles y verificación
No almacenamos documentos de identidad, selfies ni videos de verificación. La verificación puede apoyarse en proveedores externos que tratan la evidencia bajo sus propias políticas de seguridad. En nuestra base de datos solo conservamos el estado, el resultado de los checks, la fecha y la referencia de la verificación. El usuario puede conocer el resultado y solicitar revisión o apelación.

## Derechos del titular
Como titular puedes conocer, actualizar, rectificar, suprimir tus datos, revocar la autorización, solicitar prueba de la misma, ser informado sobre el uso dado y presentar quejas ante la Superintendencia de Industria y Comercio (SIC). Para ejercerlos escribe al canal de atención indicado; responderemos en los términos legales, verificando previamente tu identidad.

## Transferencias y encargados
Podemos usar encargados de tratamiento dentro y fuera de Colombia para alojamiento, almacenamiento de imágenes, correo, analítica y verificación de identidad. La verificación de identidad puede implicar la transferencia de datos a un proveedor ubicado fuera de Colombia bajo medidas contractuales y de seguridad adecuadas. Al aceptar esta política autorizas dichas transferencias cuando sean necesarias para prestar el servicio.

## Seguridad, retención y vigencia
Aplicamos medidas técnicas y organizativas razonables, incluyendo cifrado de credenciales, control de accesos, hashes de IP y minimización de datos. Conservamos los datos mientras la cuenta esté activa y durante los plazos necesarios para obligaciones legales, contables, de seguridad o defensa de reclamaciones. Los documentos de verificación almacenados temporalmente por proveedores se eliminan según sus plazos.

## Autorización
Al crear una cuenta, el titular autoriza de forma previa, expresa e informada el tratamiento de sus datos para las finalidades aquí descritas. La aceptación queda registrada con la versión de los términos y de esta política y la fecha y hora de la aceptación. Esta autorización es obligatoria para el registro y no se marca previamente.'
WHERE slug = 'privacy';
