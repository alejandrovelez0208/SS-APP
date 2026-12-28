-- HU-11: consentimiento de registro y documentos legales en espanol (Ley 1581 de 2012).
ALTER TABLE account ADD COLUMN IF NOT EXISTS terms_accepted_version VARCHAR(80);

ALTER TABLE account ADD COLUMN IF NOT EXISTS privacy_accepted_version VARCHAR(80);

ALTER TABLE account ADD COLUMN IF NOT EXISTS terms_accepted_at TIMESTAMP WITH TIME ZONE;

UPDATE legal_document
SET title = 'Terminos y condiciones del anunciante',
    version = '2026-12-28',
    active = TRUE,
    updated_at = CURRENT_TIMESTAMP,
    body = 'Estos terminos regulan el uso de la plataforma SweetScort por parte de anunciantes independientes, agencias y miembros. Al crear una cuenta declaras que eres mayor de edad, que la informacion que registras es veraz y que cuentas con facultades para aceptar estos terminos.

## Naturaleza del servicio
SweetScort es un directorio de anuncios y perfiles de acompanamiento para personas adultas. La plataforma presta servicios de publicacion, verificacion, moderacion y contacto; no organiza, intermedia ni participa en los encuentros entre usuarios. Cada anunciante es responsable del contenido, la veracidad de su perfil y del cumplimiento de las normas aplicables.

## Reglas de contenido y conducta
Esta prohibido publicar contenido de menores de edad, contenido que promueva trata de personas, explotacion sexual, violencia, acoso, suplantacion, estafa, contenido no consentido o material que infrinja derechos de terceros. Las fotos deben corresponder a la persona del perfil y contar con autorizacion para su publicacion. SweetScort puede moderar, rechazar, ocultar, pausar o retirar perfiles y anuncios que incumplan estos terminos, sin perjuicio de las acciones legales procedentes.

## Planes, creditos, pagos y garantia
Los planes, creditos, boosts y precios vigentes se muestran en la plataforma y pueden actualizarse por SweetScort. Los pagos manuales se acreditan una vez verificados por la administracion; el anunciante debe aportar un comprobante valido. Los creditos no utilizados no son reembolsables en dinero salvo obligacion legal. La garantia de contactos, cuando este habilitada, se aplica conforme a las condiciones publicadas: si un perfil cumple los requisitos y recibe menos clics de contacto validos que el minimo configurado dentro del periodo indicado, se acreditan los creditos de garantia correspondientes. Los clics internos, repetidos o fraudulentos no cuentan para la garantia.

## Verificacion de edad e identidad
La validacion de edad y la verificacion de identidad se apoyan en proveedores externos. El sello de edad verificado puede obtenerse mediante estimacion de edad o verificacion documental segun el flujo disponible. El sello de identidad verificada exige documento, prueba de vida y coincidencia facial. SweetScort no almacena copias de documentos de identidad ni selfies; solo conserva el resultado, la fecha y la referencia de la verificacion.

## Cuenta, seguridad y baja
El anunciante es responsable de mantener la confidencialidad de sus credenciales y de notificar cualquier uso no autorizado. SweetScort puede suspender o cerrar cuentas por incumplimiento, fraude o riesgo para la comunidad. El anunciante puede solicitar la baja o eliminacion de su cuenta y datos a traves de los canales de soporte, sin perjuicio de conservar la informacion exigida por ley o para defensa de reclamaciones.

## Limitacion de responsabilidad
SweetScort no garantiza la exactitud de la informacion suministrada por los anunciantes ni la disponibilidad ininterrumpida del servicio. En la medida permitida por la ley, la responsabilidad de SweetScort se limita al valor de los servicios adquiridos en los ultimos tres meses.

## Ley aplicable y contacto
Estos terminos se rigen por las leyes de la Republica de Colombia. Para consultas, reclamaciones o soporte, escribe a los canales de atencion publicados en el sitio, incluido el WhatsApp de soporte configurado por SweetScort. La version vigente y su fecha de actualizacion aparecen en la parte superior de este documento.'
WHERE slug = 'terms';

UPDATE legal_document
SET title = 'Politica de tratamiento de datos personales',
    version = '2026-12-28',
    active = TRUE,
    updated_at = CURRENT_TIMESTAMP,
    body = 'En cumplimiento de la Ley 1581 de 2012 y del Decreto 1377 de 2013, SweetScort informa como se tratan los datos personales de anunciantes, miembros y visitantes.

## Responsable del tratamiento
El responsable del tratamiento es el titular del negocio que opera bajo la marca SweetScort. El canal de atencion para ejercer derechos y presentar consultas o reclamaciones es el WhatsApp de soporte y los demas canales de contacto publicados en el sitio.

## Datos que tratamos y finalidades
Para cuentas de anunciantes independientes y agencias tratamos usuario de cuenta, correo electronico, telefono, datos del perfil publico, fotos, contenido del anuncio y registros de verificacion. Las finalidades son crear y administrar la cuenta, mostrar el perfil y los anuncios, gestionar pagos, creditos y boosts, moderar contenido, prevenir fraude, medir vistas y clics de contacto y atender soporte.

Para cuentas de miembros tratamos usuario, correo electronico, identidad y preferencias, unicamente para crear la cuenta, personalizar la experiencia y gestionar la seguridad y soporte.

## Aviso para visitantes
Los visitantes pueden consultar el directorio sin registrarse ni entregar datos personales. Para medir el rendimiento de los anuncios registramos eventos anonimos de vista, apertura de galeria y clic de contacto usando un hash irreversible de la direccion IP y del identificador del navegador (user agent), junto con la fecha del evento. No guardamos la IP en claro ni solicitamos nombre, telefono o correo a los visitantes. Los eventos internos de administracion, vista previa y la cuenta duena del anuncio se excluyen de las metricas.

## Datos sensibles y verificacion
No almacenamos documentos de identidad, selfies ni videos de verificacion. La verificacion puede apoyarse en proveedores externos que tratan la evidencia bajo sus propias politicas de seguridad. En nuestra base de datos solo conservamos el estado, el resultado de los checks, la fecha y la referencia de la verificacion. El usuario puede conocer el resultado y solicitar revision o apelacion.

## Derechos del titular
Como titular puedes conocer, actualizar, rectificar, suprimir tus datos, revocar la autorizacion, solicitar prueba de la misma, ser informado sobre el uso dado y presentar quejas ante la Superintendencia de Industria y Comercio (SIC). Para ejercerlos escribe al canal de atencion indicado; responderemos en los terminos legales, verificando previamente tu identidad.

## Transferencias y encargados
Podemos usar encargados de tratamiento dentro y fuera de Colombia para alojamiento, almacenamiento de imagenes, correo, analitica y verificacion de identidad. La verificacion de identidad puede implicar la transferencia de datos a un proveedor ubicado fuera de Colombia bajo medidas contractuales y de seguridad adecuadas. Al aceptar esta politica autorizas dichas transferencias cuando sean necesarias para prestar el servicio.

## Seguridad, retencion y vigencia
Aplicamos medidas tecnicas y organizativas razonables, incluyendo cifrado de credenciales, control de accesos, hashes de IP y minimizacion de datos. Conservamos los datos mientras la cuenta este activa y durante los plazos necesarios para obligaciones legales, contables, de seguridad o defensa de reclamaciones. Los documentos de verificacion almacenados temporalmente por proveedores se eliminan segun sus plazos.

## Autorizacion
Al crear una cuenta, el titular autoriza de forma previa, expresa e informada el tratamiento de sus datos para las finalidades aqui descritas. La aceptacion queda registrada con la version de los terminos y de esta politica y la fecha y hora de la aceptacion. Esta autorizacion es obligatoria para el registro y no se marca previamente.'
WHERE slug = 'privacy';

UPDATE app_setting
SET setting_value = '2026-12-28'
WHERE setting_key = 'terms_version';
