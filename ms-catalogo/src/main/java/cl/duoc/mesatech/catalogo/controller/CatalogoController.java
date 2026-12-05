package cl.duoc.mesatech.catalogo.controller;

import cl.duoc.mesatech.catalogo.dto.CatalogoResponse;
import cl.duoc.mesatech.catalogo.dto.CategoriaCreadaResponse;
import cl.duoc.mesatech.catalogo.dto.CategoriaRequest;
import cl.duoc.mesatech.catalogo.dto.PrioridadRequest;
import cl.duoc.mesatech.catalogo.model.Categoria;
import cl.duoc.mesatech.catalogo.model.Prioridad;
import cl.duoc.mesatech.catalogo.kafka.EventosPrioridadPublisher;
import cl.duoc.mesatech.catalogo.messaging.CategoriaPublisher;
import cl.duoc.mesatech.catalogo.messaging.EventoCategoria;
import cl.duoc.mesatech.catalogo.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints internos: solo los consume el BFF, que corre en la misma EC2 (el servicio escucha en 127.0.0.1).
 */
@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

	private final CatalogoService service;
	private final CategoriaPublisher publisher;
	private final EventosPrioridadPublisher eventosPrioridad;

	public CatalogoController(CatalogoService service, CategoriaPublisher publisher,
			EventosPrioridadPublisher eventosPrioridad) {
		this.service = service;
		this.publisher = publisher;
		this.eventosPrioridad = eventosPrioridad;
	}

	@GetMapping
	public CatalogoResponse obtenerCatalogo(@RequestParam(defaultValue = "false") boolean incluirInactivas) {
		return service.obtenerCatalogo(incluirInactivas);
	}

	// ---------- Categorías ----------

	@GetMapping("/categorias/{id}")
	public Categoria obtenerCategoria(@PathVariable Long id) {
		return service.obtenerCategoria(id);
	}

	@PostMapping("/categorias")
	public ResponseEntity<CategoriaCreadaResponse> crearCategoria(@Valid @RequestBody CategoriaRequest request) {
		// 1) Se guarda y se confirma la transacción en RDS Catálogo.
		Categoria creada = service.crearCategoria(request);
		// 2) Operación separada: publicar el evento. Si falla, la categoría ya quedó guardada (ver handler 503).
		EventoCategoria evento = publisher.publicarCreacion(creada);
		return ResponseEntity.status(HttpStatus.CREATED).body(CategoriaCreadaResponse.de(creada, evento.eventId()));
	}

	@PutMapping("/categorias/{id}")
	public Categoria actualizarCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaRequest request) {
		return service.actualizarCategoria(id, request);
	}

	@DeleteMapping("/categorias/{id}")
	public ResponseEntity<Void> eliminarCategoria(@PathVariable Long id) {
		service.eliminarCategoria(id);
		return ResponseEntity.noContent().build();
	}

	// ---------- Prioridades ----------

	@GetMapping("/prioridades/{id}")
	public Prioridad obtenerPrioridad(@PathVariable Long id) {
		return service.obtenerPrioridad(id);
	}

	@PostMapping("/prioridades")
	public ResponseEntity<Prioridad> crearPrioridad(@Valid @RequestBody PrioridadRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.crearPrioridad(request));
	}

	@PutMapping("/prioridades/{id}")
	public Prioridad actualizarPrioridad(@PathVariable Long id, @Valid @RequestBody PrioridadRequest request) {
		String nombreAnterior = service.obtenerPrioridad(id).getNombre();
		Prioridad actualizada = service.actualizarPrioridad(id, request);
		// La actualización guardada origina el evento solo si el texto del nombre cambió
		if (!nombreAnterior.equals(actualizada.getNombre())) {
			eventosPrioridad.nombreCambiado(actualizada, nombreAnterior);
		}
		return actualizada;
	}

	@DeleteMapping("/prioridades/{id}")
	public ResponseEntity<Void> eliminarPrioridad(@PathVariable Long id) {
		service.eliminarPrioridad(id);
		return ResponseEntity.noContent().build();
	}
}
