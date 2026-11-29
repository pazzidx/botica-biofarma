import { useEffect, useState } from 'react';
import { Printer, X } from 'lucide-react';
import { formatearFechaHoraTicket, formatearMontoTicket } from './ticketTermicoUtils.js';
import './TicketTermico.css';

export default function TicketTermico({ ticket, onCerrar }) {
  const [ancho, setAncho] = useState('58');

  useEffect(() => {
    const limpiarImpresion = () => document.body.classList.remove('ticket-printing');
    window.addEventListener('afterprint', limpiarImpresion);
    return () => {
      window.removeEventListener('afterprint', limpiarImpresion);
      limpiarImpresion();
    };
  }, []);

  function imprimir() {
    document.body.classList.add('ticket-printing');
    window.print();
  }

  if (!ticket) return null;

  return (
    <section className="ticket-display" aria-label="Ticket interno de venta">
      <article className="ticket-termico" data-ancho={ancho}>
        <header className="ticket-encabezado">
          <strong>{ticket.encabezado}</strong>
          <span>{ticket.tipoComprobante}</span>
        </header>

        <dl className="ticket-datos">
          <div><dt>Operación</dt><dd>{ticket.numeroOperacion}</dd></div>
          <div><dt>Ticket</dt><dd>{ticket.numeroTicket}</dd></div>
          <div><dt>Fecha</dt><dd>{formatearFechaHoraTicket(ticket.fechaHora)}</dd></div>
          <div><dt>Atendió</dt><dd>{ticket.trabajadoraResponsable} ({ticket.codigoTrabajadora})</dd></div>
        </dl>

        <table className="ticket-items">
          <thead>
            <tr>
              <th>Producto / lote</th>
              <th>Cant.</th>
              <th>Importe</th>
            </tr>
          </thead>
          <tbody>
            {ticket.items.map(item => (
              <tr key={item.idDetalle}>
                <td>
                  <strong>{item.nombreProducto}</strong>
                  <small>Lote: {item.numeroLote}</small>
                  <small>{formatearMontoTicket(item.precioUnitario, ticket.simboloMoneda)} x {item.cantidad}</small>
                </td>
                <td>{item.cantidad}</td>
                <td>{formatearMontoTicket(item.subtotal, ticket.simboloMoneda)}</td>
              </tr>
            ))}
          </tbody>
        </table>

        <footer className="ticket-totales">
          <div><span>Unidades</span><strong>{ticket.totalUnidades}</strong></div>
          <div className="ticket-total">
            <span>TOTAL ({ticket.codigoMoneda})</span>
            <strong>{formatearMontoTicket(ticket.total, ticket.simboloMoneda)}</strong>
          </div>
          <p>Gracias por su compra</p>
        </footer>
      </article>

      <div className="ticket-actions">
        <label>
          Ancho de papel
          <select value={ancho} onChange={event => setAncho(event.target.value)}>
            <option value="58">58 mm</option>
            <option value="80">80 mm</option>
          </select>
        </label>
        <button type="button" className="consulta-submit-btn" onClick={imprimir}>
          <Printer size={16} /> Imprimir ticket
        </button>
        {onCerrar && (
          <button type="button" className="ticket-close-btn" onClick={onCerrar} aria-label="Cerrar ticket">
            <X size={16} /> Cerrar
          </button>
        )}
      </div>
    </section>
  );
}
